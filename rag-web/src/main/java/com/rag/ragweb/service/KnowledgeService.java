package com.rag.ragweb.service;

import com.itheima.ragcommon.QwenResponse;

public interface KnowledgeService {
    //根据用户的提问查找分段(可查询用户账户下的所有文档)
    QwenResponse findChunkByUserUUID(String userQuestion);
}
