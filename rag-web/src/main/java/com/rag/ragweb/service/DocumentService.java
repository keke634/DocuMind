package com.rag.ragweb.service;

import com.rag.ragweb.pojo.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

@Service
public interface DocumentService {
    //上传文档功能
    Document uploadDocument(String fileName, InputStream documentInputStream, Long fileSize) throws IOException, Exception;


}
