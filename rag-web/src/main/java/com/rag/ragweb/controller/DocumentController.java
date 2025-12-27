package com.rag.ragweb.controller;

import com.itheima.ragcommon.QwenResponse;
import com.itheima.ragcommon.Result;
import com.rag.ragweb.dto.QueryParamBydocumentId;
import com.rag.ragweb.pojo.Document;
import com.rag.ragweb.service.DocumentService;
import com.rag.ragweb.service.KnowledgeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;


@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    @Autowired
    private DocumentService documentService;
    @Autowired
    private KnowledgeService knowledgeService;

    //文档上传
    @PostMapping("/upload")
    public Result<Document> documentUpload(@RequestParam("file") MultipartFile file) throws IOException {
        Document document = documentService.uploadDocument(file);
        return Result.success(document);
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
