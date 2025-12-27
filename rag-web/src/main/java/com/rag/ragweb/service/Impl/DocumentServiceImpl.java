package com.rag.ragweb.service.Impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.ragcommon.ThreadLocal.UserData;
import com.itheima.ragcommon.exceptionals.UnauthorizedException;
import com.itheima.ragcommon.pojo.User;
import com.itheima.ragcommon.utils.Blocking;
import com.itheima.ragcommon.utils.Parse;
import com.itheima.ragcommon.utils.Vector;
import com.rag.ragweb.pojo.Document;
import com.rag.ragweb.pojo.KnowledgeChunk;
import com.rag.ragweb.repository.DocumentRepository;
import com.rag.ragweb.repository.KnowledgeChunkRepository;
import com.rag.ragweb.service.DocumentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class DocumentServiceImpl implements DocumentService {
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
    @Value("${document.storage.max-size}")
    private Long fileMaxSize;
    @Value("${document.storage.path}")
    private String path;
    @Value("${document.storage.allowed-types}")
    private String allowedTypeStr;
    private Set<String> allowedTypeSet;


    //把配置文件中允许文件类型的后缀存进集合里面
    public Set<String> allowTypes() {
        allowedTypeSet = new HashSet<>(
                Arrays.<String>stream(allowedTypeStr.split(","))
                        .map(s -> s.trim())         // 此时s是String类型，可调用trim()
                        .map(s -> s.toLowerCase())  // 此时s是String类型，可调用toLowerCase()
                        .toList()
        );
        return allowedTypeSet;
    }

    //文档上传功能(上传加分块向量)
    @Transactional
    @Override
    public Document uploadDocument(MultipartFile file) throws IOException {
        Optional<User> entityOptionalUser = UserData.getUserData();
        allowedTypeSet = allowTypes();
        log.info("开始上传文件：{}", file);
        //获取输入流
        InputStream inputStream = file.getInputStream();
        String fileName = Objects.requireNonNull(file.getOriginalFilename());
        //1.校验文件是否为空
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        //2.校验文件大小
        long fileSize = file.getSize();
        if (fileSize > fileMaxSize) {
            throw new IllegalArgumentException("文件不得大于:" + fileMaxSize);
        }
        //3.校验文件类型,\\.才是代表文件分割的.
        String[] fileNameParts = fileName.split("\\.");
        //文件后缀
        String fileSuffix = fileNameParts[(fileNameParts.length - 1)].toLowerCase();
        if (!(allowedTypeSet.contains(fileSuffix))) {
            throw new IllegalArgumentException("允许文件的类型为：" + allowedTypeSet);
        }
        //创建文件夹对象，主要看形参，如果只有一个就代表文件夹
        File dir = new File(path);
        if (!dir.exists()) {
            boolean success = dir.mkdir();
            if (success) {
                log.info("文件夹创建成功");
            } else {
                log.info("文件夹创建失败");
            }
        }
        //创建文件对象,第一个形参代表文件夹,第二个代表文件名
        File targetFile = new File(dir, fileName);
        //前面都是创建文件路径，这里就是把文件存到路径里面
        file.transferTo(targetFile);
        //通过流把文档解析成纯文本
        String text = parse.parseMethod(inputStream, fileSuffix);
        String filePath = path + fileName;
        //文档表保存
        Document document = new Document();
        document.setName(fileName);
        document.setFileSize(fileSize);
        document.setOriginalName(fileName);
        document.setFilePath(filePath);
        document.setStatus(1);
        document.setFileType(fileNameParts[(fileNameParts.length - 1)].toLowerCase());
        document.setUpdateTime(LocalDateTime.now());
        document.setCreateTime(LocalDateTime.now());
        document.setTextContent(text);
        if (entityOptionalUser.isPresent()) {
            UUID userUUID = entityOptionalUser.get().getUserUUID();
            document.setUserUUID(userUUID);
        } else {
            throw new UnauthorizedException("登录信息不存在,请重新登录");
        }
        Document saveDocument = documentRepository.save(document);
        //分块表保存
        Long documentId = saveDocument.getId();
        List<String> chunks = blocking.chunkText(text);
        //把文本转换成向量
        List<List<Double>> vectors = vector.uploadVector(chunks);
        log.info("文本转向量");
        int chunkIndex = 1;
        List<KnowledgeChunk> knowledgeChunks = new ArrayList<KnowledgeChunk>();
        for (String chunk : chunks) {
            KnowledgeChunk knowledgeChunk = new KnowledgeChunk();
            knowledgeChunk.setDocumentId(documentId);
            knowledgeChunk.setContent(chunk);
            knowledgeChunk.setChunkIndex(chunkIndex);
            knowledgeChunk.setCreateTime(LocalDateTime.now());
            //把list的向量变成float[]
            List<Double> vectorList = vectors.get((chunkIndex - 1));
            double[] vectorDouble = new double[vectorList.size()];
            for (int i = 0; i < vectorList.size(); i++) {
                vectorDouble[i] = vectorList.get(i);
            }
            knowledgeChunk.setVector(vectorDouble);
            knowledgeChunk.setMetadata(buildMetaData(fileName, fileSuffix, filePath, chunk, chunkIndex));
            UUID userUUID = entityOptionalUser.get().getUserUUID();
            knowledgeChunk.setUserUUID(userUUID);
            knowledgeChunk.setIs_valid(1);
            knowledgeChunks.add(knowledgeChunk);
            chunkIndex += 1;
        }
        knowledgeChunkRepository.saveAll(knowledgeChunks);
        return saveDocument;
    }

    //创建元数据
    public String buildMetaData(String fileName, String fileSuffix, String filePath, String chunk, Integer chunkIndex) {
        ObjectMapper objectMapper = new ObjectMapper();
        Map<String, Object> metaDataMap = new HashMap<>();
        metaDataMap.put("document_name", fileName);
        metaDataMap.put("document_type", fileSuffix);
        metaDataMap.put("document_path", filePath);
        metaDataMap.put("chunk_length", chunk.length());
        try {
            return objectMapper.writeValueAsString(metaDataMap);
        } catch (JsonProcessingException e) {
            log.error("元数据{}序列化失败", chunkIndex);
            throw new RuntimeException("元数据序列化失败");
        }
    }
}



