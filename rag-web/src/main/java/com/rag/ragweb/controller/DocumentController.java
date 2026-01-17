package com.rag.ragweb.controller;

import com.itheima.ragcommon.QwenResponse;
import com.itheima.ragcommon.Result;
import com.itheima.ragcommon.utils.FileUploadUtil;
import com.rag.ragweb.dto.QueryParamBydocumentId;
import com.rag.ragweb.pojo.Document;
import com.rag.ragweb.service.DocumentService;
import com.rag.ragweb.service.KnowledgeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.Set;


@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {
    @Autowired
    private FileUploadUtil fileUploadUtil;
    @Autowired
    private DocumentService documentService;
    @Autowired
    private KnowledgeService knowledgeService;
    @Value("${document.storage.max-size}")
    private Integer fileMaxSize;

    //文档上传
    @PostMapping("/upload")
    public Result<Document> documentUpload(@RequestParam("file") MultipartFile file) throws Exception {
        String fileName = Objects.requireNonNull(file.getOriginalFilename());
        Set<String> allowTypes = fileUploadUtil.getAllowType();
        String fileSuffix = fileUploadUtil.getFileSuffix(fileName);
        long fileSize = file.getSize();
        if (file.isEmpty()) {
            throw new IllegalArgumentException("文件不允许为空");
        }
        if (!allowTypes.contains(fileSuffix)) {
            throw new IllegalArgumentException("允许的文件类型为：" + allowTypes);
        }
        if (fileSize > fileMaxSize) {
            throw new IllegalArgumentException("文件超过允许的最大大小，最大大小为:" + fileMaxSize);
        }
        InputStream documentStream = file.getInputStream();
        try {
            Document document = documentService.uploadDocument(fileName, documentStream, fileSize);
            return Result.success(document);
        } catch (IOException e) {
            throw new IOException("文件读取失败", e);
        } catch (Exception e) {
            throw new Exception("文件处理失败", e);
        }
    }

    //用户提问
    @PostMapping("/query")
    public Result<QwenResponse> knowledgeChunkQuery(@RequestBody QueryParamBydocumentId param) {
        String userQuestion = param.getUserQuestion();
        QwenResponse response = knowledgeService.findChunkByUserUUID(userQuestion);
        return Result.success(response);
    }

    //查询用户
}
