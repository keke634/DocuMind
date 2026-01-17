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
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


@Slf4j
@Service
public class KnowledgeServiceImpl implements KnowledgeService {
    private static final String REDIS_KEY_USER_CHAT_HISTORY = "user_chat_history:";
    private static final String USER_MESSAGE_NOT_EXIST_EXCEPTION = "用户信息不存在,请先登录再执行此操作";
    private static final String QUESTION_EXCEPTION = "问题处理失败，请重试";
    private static final String VECTOR_SIGN = "\"";
    private static final String VECTOR_DELIMITER = ",";
    private static final String VECTOR_PREFIX = "[";
    private static final String VECTOR_SUFFIX = "]";
    private static final int DELETE_INDEX = 0;
    @Autowired
    private KnowledgeChunkMapper knowledgeChunkMapper;
    @Autowired
    private Vector vector;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private Use_qwen useQwen;
    @Value("${redis.timeout}")
    private Integer redisTimeOut;
    @Value("${zhipu.history.max-count}")
    private Integer historyMaxCount;


    //把history保存到redis
    public void saveHistoryToRedis(List<List<String>> history, UUID userUUID) {
        String key = REDIS_KEY_USER_CHAT_HISTORY + userUUID.toString();
        redisTemplate.opsForValue().set(key, history, redisTimeOut, TimeUnit.SECONDS);
    }

    //从redis中获取history
    public List<List<String>> getHistoryToRedis(String userUUID) {
        String key = REDIS_KEY_USER_CHAT_HISTORY + userUUID;
        Object redisObj = redisTemplate.opsForValue().get(key);
        if (redisObj == null) {
            log.info("用户:{}还没有历史问答", userUUID);
            //没有历史问答就返回一个空list
            return Collections.emptyList();
        }
        //把object类型的history转成list的
        List<List<String>> redisHistory = Use_qwen.objToDoubleList(redisObj);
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
        if (userOptional.isPresent()) {
            userUUID = userOptional.get().getUserUUID();
        } else {
            throw new UnauthorizedException(USER_MESSAGE_NOT_EXIST_EXCEPTION);
        }
        List<String> userQuestionList = new ArrayList<>();
        userQuestionList.add(userQuestion);
        //把用户的问题转成向量
        List<List<Double>> userQuestionVector = vector.uploadVector(userQuestionList);
        if (userQuestionVector == null || userQuestionVector.isEmpty() || userQuestionVector.get(0).isEmpty()) {
            log.error("用户问题向量转换失败，向量为空");
            throw new RuntimeException(QUESTION_EXCEPTION);
        }
        //向量的格式大概是[6.112,7.77]，但数据库中是存不了List<double>这种类型。所以把向量里面的每一个值转换成string再用，分隔,最后用[]包裹,就变成了["6.112","7.77"]List<String>
        //.findFirst()，.collect这些是流中止元素，流执行到这些元素就会中止，这时就能拿到流的实际值
        String vectorStr = IntStream.range(0, userQuestionVector.size())
                .mapToObj(index -> userQuestionVector.get(index).stream()
                        .map(value -> value.toString())
                        .collect(Collectors.joining(VECTOR_DELIMITER, VECTOR_PREFIX, VECTOR_SUFFIX)))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(QUESTION_EXCEPTION));
        log.info("向量转字符串格式成功");
        //调用mapper在数据库中查找和这个向量相似的文档分块，但是这里查询到的是全部字段，我们只需要文本字段
        List<KnowledgeChunk> chunks = knowledgeChunkMapper.findChunkByUserUUID(userUUID, vectorStr);
        List<String> docuMind;
        if (CollectionUtils.isEmpty(chunks)) {
            log.info("用户:{}未检索到相似分块", userUUID);
            docuMind = Collections.emptyList();
        } else {
            log.info("正在提取用户的相关文档");
            docuMind = chunks.stream()
                    .map(knowledgeChunk -> knowledgeChunk.getContent())
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(docuMind)) {
                log.error("用户：{}的相关文档提取失败", userUUID);
            }
            log.info("用户:{}的相关文档:{}提取成功", userUUID, docuMind);
        }
        //从redis中获取对应userId的history
        List<List<String>> history = getHistoryToRedis(userUUID.toString());

        //创建提问的类，里面装历史问答和问题和文档
        QwenQuestion question = new QwenQuestion();
        question.setHistory(history);
        question.setQuestion(userQuestion);
        question.setDocuMind(docuMind);
        //QwenResponse类是用来接收模型回答的类,qwen.qwenAsk(question)这里就是调用向模型提问的方法
        QwenResponse response = useQwen.qwenAsk(question);
        //获取最新问答并保存到redis中
        List<String> qa = response.getQa();
        if (CollectionUtils.isNotEmpty(qa)) {
            List<List<String>> modifiableHistory = new ArrayList<>(history);
            modifiableHistory.add(qa);
            if (modifiableHistory.size() > historyMaxCount) {
                modifiableHistory.remove(DELETE_INDEX);
            }
            saveHistoryToRedis(modifiableHistory, userUUID);
        } else {
            log.warn("用户:{}的新问答值为空,未更新历史问答", userUUID);
        }
        return response;
    }
}
