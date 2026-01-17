package com.rag.ragweb.service.Impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.ragcommon.ThreadLocal.UserData;
import com.itheima.ragcommon.exceptionals.UnauthorizedException;
import com.itheima.ragcommon.pojo.User;
import com.itheima.ragcommon.utils.*;
import com.itheima.ragcommon.utils.Vector;
import com.rag.ragweb.pojo.Document;
import com.rag.ragweb.pojo.KnowledgeChunk;
import com.rag.ragweb.repository.DocumentRepository;
import com.rag.ragweb.repository.KnowledgeChunkRepository;
import com.rag.ragweb.service.DocumentService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Slf4j
@Service
public class DocumentServiceImpl implements DocumentService {
    private static final Integer DOCUMENT_STATUS_VALID = 1;
    private static final Integer DOCUMENT_STATUS_INVALID = 0;
    private static final Integer CHUNK_IS_VALID = 1;
    private static final Integer CHUNK_IS_INVALID = 0;
    // 新增：元数据key常量
    private static final String META_DATA_DOCUMENT_NAME = "document_name";
    private static final String META_DATA_DOCUMENT_TYPE = "document_type";
    private static final String META_DATA_DOCUMENT_PATH = "document_path";
    private static final String META_DATA_CHUNK_LENGTH = "chunk_length";
    private static final String USER_MESSAGE_NOT_EXIST_EXCEPTION = "用户信息不存在,请先登录再执行此操作";
    @Autowired
    private TargetFileUtil targetFileUtil;
    @Autowired
    private DocumentRepository documentRepository;
    @Autowired
    private KnowledgeChunkRepository knowledgeChunkRepository;
    @Autowired
    private Parse parse;
    @Autowired
    private Blocking blocking;
    @Autowired
    private Vector vector;
    @Autowired
    private FileUploadUtil fileUploadUtil;
    @Value("${document.storage.max-size}")
    private Long fileMaxSize;
    @Value("${document.storage.path}")
    private String path;
    @Value("${document.storage.allowed-types}")
    private String allowedTypeStr;
    @Value("${document.storage.split-sign}")
    private String splitSign;

    //文档上传功能(上传加分块向量)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Document uploadDocument(String fileName, InputStream documentInputStream, Long fileSize) throws Exception {
        //获取用户uuid
        Optional<User> userOptional = UserData.getUserData();
        UUID userUUID;
        if (userOptional.isPresent()) {
            userUUID = userOptional.get().getUserUUID();
        } else {
            throw new UnauthorizedException(USER_MESSAGE_NOT_EXIST_EXCEPTION);
        }
        Optional<User> entityOptionalUser = UserData.getUserData();
        Set<String> allowedTypeSet = fileUploadUtil.getAllowType();
        log.info("开始上传文件：{}", fileName);
        //获取文件后缀
        String fileSuffix = fileUploadUtil.getFileSuffix(fileName);
        if (!(allowedTypeSet.contains(fileSuffix))) {
            throw new IllegalArgumentException("允许文件的类型为：" + allowedTypeSet);
        }
        //用于存储输入流的字节
        byte[] fileBytes;
        //用于存当前文件的大小，流的方式读取，在while循环中逐渐增加
        long currentFileSize = 0;
        //把documentInputStream流写到一个输出流bos中，校验文件实际大小是否符合要求
        try (
                //bis是documentInputStream输入流，bos是输出流，先把输入流存入输出流，校验文件的实际大小，输出流是个内存区
                InputStream bis = documentInputStream;
                ByteArrayOutputStream bos = new ByteArrayOutputStream()
        ) {
            //buffer是中间存放点,一次最多存放4mb,就是通过bis读取documentInputStream里面，读够了，就通过bos传给targetFile

            byte[] buffer = new byte[4096];
            int byteRead;
            //先把buffer读取到的大小赋值给byteRead,如果为-1就代表文件读完了
            while ((byteRead = bis.read(buffer)) != -1) {
                currentFileSize += byteRead;
                if (currentFileSize > fileMaxSize) {
                    throw new IllegalArgumentException("文件实际大小超出限制，最大允许：" + fileMaxSize + "字节");
                }
                //代表从buffer的0位置开始读取byteRead大小的文件
                bos.write(buffer, 0, byteRead);
            }
            //把输出流中的字节放入fileBytes,这样后面文件的读取解析就通过fileBytes了
            fileBytes = bos.toByteArray();
        } catch (IOException e) {
            throw new IOException("文件存取失败", e);
        } catch (Exception e) {
            throw new Exception("文件存取失败", e);
        }

        //确定文件的存储目录
        File dir = new File(path);
        if (!dir.exists()) {
            boolean success = dir.mkdirs();
            if (success) {
                log.info("文件夹创建成功");
            } else {
                log.info("文件夹创建失败");
                throw new RuntimeException("文件夹创建失败");
            }
        }
        //创建目标文件
        File targetFile = new File(dir, fileName);
        //把文件写到目标文件中
        try (
                BufferedInputStream bis = new BufferedInputStream(new ByteArrayInputStream(fileBytes));
                BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(targetFile))
        ) {
            byte[] buffer = new byte[4096];
            int byteRead;
            while ((byteRead = bis.read(buffer)) != -1) {
                bos.write(buffer, 0, byteRead);
            }
            bos.flush();
            log.info("文件写入成功");
        } catch (IOException e) {
            log.error("文件:{}写入失败", targetFile);
            targetFileUtil.deleteTargetFile(targetFile);
            throw new IOException("文件写入失败", e);
        } catch (Exception e) {
            log.error("文件:{}写入失败", targetFile);
            targetFileUtil.deleteTargetFile(targetFile);
            throw new Exception("文件写入失败", e);
        }

        //通过new ByteArrayInputStream包装复制流fileBytes把文档解析成纯文本
        String text = parse.parseMethod(new ByteArrayInputStream(fileBytes), fileSuffix);
        text = StringUtils.trimToEmpty(text);
        if (text.isEmpty()) {
            log.error("文件{}解析后无有效文本", targetFile);
            deleteTargetFile(targetFile);
            throw new IllegalArgumentException("文件解析后无有效文本");
        }
        String filePath = targetFile.getAbsolutePath();
        //文档表保存
        Document document = new Document();
        document.setName(fileName);
        document.setFileSize(currentFileSize);
        document.setOriginalName(fileName);
        document.setFilePath(filePath);
        document.setStatus(DOCUMENT_STATUS_VALID);
        document.setFileType(fileSuffix);
        document.setUpdateTime(LocalDateTime.now());
        document.setCreateTime(LocalDateTime.now());
        document.setTextContent(text);
        document.setUserUUID(userUUID);
        Document saveDocument = documentRepository.save(document);
        //分块表保存
        Long documentId = saveDocument.getId();
        List<String> chunks = blocking.chunkText(text);
        if (CollectionUtils.isEmpty(chunks)) {
            log.error("分块后文本为空");
            deleteTargetFile(targetFile);
            throw new IllegalArgumentException("分块后文本无有效内容");
        }
        log.info("文本分块完成");
        //把文本转换成向量
        List<List<Double>> vectors = vector.uploadVector(chunks);
        if (CollectionUtils.isEmpty(vectors)) {
            log.error("文本:{}向量转换失败:分块数:{},向量数:{}", fileName, chunks.size(), vectors.size());
            deleteTargetFile(targetFile);
            throw new IllegalArgumentException("文件转换向量后无有效向量");
        }
        log.info("文件:{}转换向量成功", fileName);
        if (chunks.size() != vectors.size()) {
            log.error("文本分块数量和文本向量数量不一致");
            deleteTargetFile(targetFile);
            throw new IllegalArgumentException("向量数量和文本分块数量不一致");
        }
        //遍历创建knowledgeChunk对象,最后通过knowledgeChunkRepository一次性保存到数据库
        //IntStream.range就是创建一个指定大小的能获取到索引的流
        List<KnowledgeChunk> knowledgeChunks = IntStream.range(0, chunks.size())
                .mapToObj(index -> {
                    String chunk = chunks.get(index);
                    KnowledgeChunk knowledgeChunk = new KnowledgeChunk();
                    knowledgeChunk.setDocumentId(documentId);
                    knowledgeChunk.setContent(chunk);
                    knowledgeChunk.setChunkIndex(index + 1);
                    knowledgeChunk.setCreateTime(LocalDateTime.now());
                    knowledgeChunk.setMetadata(buildMetaData(fileName, fileSuffix, filePath, chunk, index));
                    knowledgeChunk.setIs_valid(CHUNK_IS_VALID);
                    knowledgeChunk.setUserUUID(userUUID);
                    //.Stream就是将对应的容器转换成流对象，只能拿到对应的值，但没有索引
                    double[] vectorDouble = vectors.get(index)
                            .stream()
                            .mapToDouble(d -> d.doubleValue())
                            .toArray();
                    knowledgeChunk.setVector(vectorDouble);
                    return knowledgeChunk;
                }).collect(Collectors.toList());
        knowledgeChunkRepository.saveAll(knowledgeChunks);
        return saveDocument;
    }

    //创建元数据
    public String buildMetaData(String fileName, String fileSuffix, String filePath, String chunk, Integer chunkIndex) {
        ObjectMapper objectMapper = new ObjectMapper();
        Map<String, Object> metaDataMap = new HashMap<>();
        metaDataMap.put(META_DATA_DOCUMENT_NAME, fileName);
        metaDataMap.put(META_DATA_DOCUMENT_TYPE, fileSuffix);
        metaDataMap.put(META_DATA_DOCUMENT_PATH, filePath);
        metaDataMap.put(META_DATA_CHUNK_LENGTH, chunk.length());
        try {
            return objectMapper.writeValueAsString(metaDataMap);
        } catch (JsonProcessingException e) {
            log.error("元数据{}序列化失败", chunkIndex);
            throw new RuntimeException("元数据序列化失败");
        }
    }

    //删除对应文件
    private void deleteTargetFile(File targetFile) {
        if (targetFile.exists()) {
            targetFileUtil.deleteTargetFile(targetFile);
            log.info("脏文件已删除");
        }
    }
}



