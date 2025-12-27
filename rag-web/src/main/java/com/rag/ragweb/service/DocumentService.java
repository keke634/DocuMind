package com.rag.ragweb.service;

import com.rag.ragweb.pojo.Document;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public interface DocumentService {
    //上传文档功能
    Document uploadDocument(MultipartFile file) throws IOException;


}
