package com.rag.ragweb.service.Impl;

import com.itheima.ragcommon.QwenQuestion;
import com.itheima.ragcommon.QwenResponse;
import com.itheima.ragcommon.ThreadLocal.UserData;
import com.itheima.ragcommon.exceptionals.UnauthorizedException;
import com.itheima.ragcommon.pojo.User;
import com.itheima.ragcommon.utils.Use_qwen;
import com.itheima.ragcommon.utils.Vector;
import com.rag.ragweb.mapper.KnowledgeChunkMapper;
import com.rag.ragweb.pojo.KnowledgeChunk;
import com.rag.ragweb.service.KnowledgeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;


@Slf4j
@Service
public class KnowledgeServiceImpl implements KnowledgeService {
    private static final String test_userId = "testUserId01";
    @Autowired
    private KnowledgeChunkMapper knowledgeChunkMapper;
    @Autowired
    private Vector vector;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private Use_qwen useQwen;


    //把history保存到redis
    public void saveHistoryToRedis(List<List<String>> history) {
        String key = test_userId;
        redisTemplate.opsForValue().set(key, history, 3600, TimeUnit.SECONDS);
    }

    //从redis中获取history
    public List<List<String>> getHistoryToRedis(String userId) {
        //把object类型的history转成list的
        List<List<String>> redisHistory = Use_qwen.objToDoubleList(redisTemplate.opsForValue().get(userId));
        if (!redisHistory.isEmpty()) {
            return redisHistory;
        }
        //数据为空时就返回一个空list
        return new ArrayList<List<String>>();
    }


    @Override
    public QwenResponse findChunkByUserUUID(String userQuestion) {
        //获取用户uuid
        Optional<User> userOptional = UserData.getUserData();
        UUID userUUID;
        Integer is_valid;
        if (userOptional.isPresent()) {
            userUUID = userOptional.get().getUserUUID();
        } else {
            throw new UnauthorizedException("用户信息不存在,请先登录再执行此操作");
        }
        List<String> userQuestionList = new ArrayList<>();
        userQuestionList.add(userQuestion);
        //把用户的问题转成向量
        List<List<Double>> userQuestionVector = vector.uploadVector(userQuestionList);
        StringBuilder vectorBuilder = new StringBuilder("[");
        for (int i = 0; i < userQuestionVector.get(0).size(); i++) {
            if (i > 0) {
                vectorBuilder.append(",");
            }
            vectorBuilder.append(userQuestionVector.get(0).get(i));
        }
        vectorBuilder.append("]");
        String vectorStr = vectorBuilder.toString();
        //调用mapper在数据库中查找和这个向量相似的文档分块，但是这里查询到的是全部字段，我们只需要文本字段
        List<KnowledgeChunk> chunks = knowledgeChunkMapper.findChunkByUserUUID(userUUID, vectorStr);
        //这是用来装对应的文档分块的文本字段，然后传给模型api
        List<String> docuMind = new ArrayList<>();
        //从redis中获取对应userId的history
        List<List<String>> history = getHistoryToRedis(test_userId);
        for (KnowledgeChunk chunk : chunks) {
            String content = chunk.getContent();
            if (content != null) {
                docuMind.add(content);
                log.info(content);
            }
        }

        //创建提问的类，里面装历史问答和问题和文档
        QwenQuestion question = new QwenQuestion();
        question.setHistory(history);
        question.setQuestion(userQuestion);
        question.setDocuMind(docuMind);
        //QwenResponse类是用来接收模型回答的类,qwen.qwenAsk(question)这里就是调用向模型提问的方法
        QwenResponse response = useQwen.qwenAsk(question);
        //获取最新问答并保存到redis中
        List<String> qa = response.getQa();
        history.add(qa);
        if (history.size() > 5) {
            history.remove(0);
        }
        saveHistoryToRedis(history);
        return response;
    }
}
