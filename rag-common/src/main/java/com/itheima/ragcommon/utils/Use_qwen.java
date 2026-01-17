package com.itheima.ragcommon.utils;

import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.TypeReference;
import com.itheima.ragcommon.QwenQuestion;
import com.itheima.ragcommon.QwenResponse;
import com.itheima.ragcommon.constants.RagReturnCode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Component
public class Use_qwen {
    private static final String ROLE = "role";
    private static final String CONTENT = "content";
    private static final String ROLE_SYSTEM = "system";
    private static final String ROLE_USER = "user";
    private static final String ROLE_ASSISTANT = "assistant";
    private static final String JSON_REQUEST_MODEL = "model";
    private static final String JSON_REQUEST_MESSAGES = "messages";
    private static final String JSON_REQUEST_TEMPERATURE = "temperature";
    private static final String JSON_REQUEST_MAX_TOKEN = "max_tokens";
    private static final String JSON_REQUEST_STREAM = "stream";
    private static final String JSON_RESPONSE_CHOICES = "choices";
    private static final String JSON_RESPONSE_MESSAGE = "message";
    @Autowired
    private RestTemplate restTemplate;
    @Value("${zhipu.api.key}")
    private String zhiPuKey;
    @Value("${zhipu.api.url}")
    private String zhiPuUrl;
    @Value("${zhipu.api.model}")
    private String modelName;
    //对模型的提示词
    @Value("${zhipu.prompt.system-prefix}")
    private String systemPrefix;
    @Value("${zhipu.prompt.document-start-mark}")
    private String startMark;
    @Value("${zhipu.prompt.document-end-mark}")
    private String endMark;
    @Value("${zhipu.api.temperature}")
    private String temperature;
    @Value("${zhipu.api.max-token}")
    private String maxToken;
    @Value("${zhipu.api.stream}")
    private Boolean stream;
    @Value("${zhipu.prompt.success-msg}")
    private String successMsg;
    @Value("${zhipu.prompt.error-api-exception}")
    private String apiException;
    @Value("${zhipu.prompt.error-api-fail}")
    private String apiFail;
    @Value("${zhipu.prompt.empty-doc-prompt}")
    private String emptyDoc;

    //把object类型的嵌套list转成纯正的嵌套list，
    // 因为Map<String, Object> responseMap = response.getBody();导致全部的参数都是object类型的
    public static List<List<String>> objToDoubleList(Object obj) {
        List<List<String>> result = new ArrayList<>();
        if (obj == null || !(obj instanceof List)) {
            return result;
        }
        List<?> objLists = (List<?>) obj;
        for (Object i : objLists) {
            List<String> List2 = new ArrayList<>();
            if (i == null || !(i instanceof List)) {
                continue;
            }
            List<?> innerList = (List<?>) i;
            for (Object element : innerList) {
                if (element != null && element instanceof String) {
                    List2.add((String) element);
                }
            }
            if (!List2.isEmpty()) {
                result.add(List2);
            }
        }
        return result;
    }

    //向智普模型发请求
    public QwenResponse qwenAsk(QwenQuestion qwen) {
        List<Map<String, String>> messages = new ArrayList<>();
        //依靠的文档
        Map<String, String> docuMend = new HashMap<>();
        docuMend.put(ROLE, ROLE_SYSTEM);
        docuMend.put(CONTENT, documindToString(qwen.getDocuMind()));
        messages.add(docuMend);
        List<List<String>> historys = qwen.getHistory();
        //历史问答
        if (historys != null && !historys.isEmpty()) {
            List<Map<String, String>> historyMapList = historyAdd(historys);
            messages.addAll(historyMapList);
        }
        //用户的问题
        Map<String, String> userQuestion = new HashMap<>();
        userQuestion.put(ROLE, ROLE_USER);
        userQuestion.put(CONTENT, qwen.getQuestion());
        messages.add(userQuestion);
        //构造一个json格式的请求
        JSONObject requestBody = new JSONObject();
        requestBody.put(JSON_REQUEST_MODEL, modelName);
        requestBody.put(JSON_REQUEST_MESSAGES, messages);
        requestBody.put(JSON_REQUEST_TEMPERATURE, temperature);
        requestBody.put(JSON_REQUEST_MAX_TOKEN, maxToken);
        requestBody.put(JSON_REQUEST_STREAM, stream);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + zhiPuKey);
        HttpEntity<String> httpEntity = new HttpEntity<>(requestBody.toString(), headers);
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    zhiPuUrl,
                    HttpMethod.POST,
                    httpEntity,
                    String.class
            );
            if (response.getStatusCode().is2xxSuccessful()) {
                Map<String, Object> responseMap = JSONObject.parseObject(response.getBody(), new TypeReference<Map<String, Object>>() {
                });
                List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get(JSON_RESPONSE_CHOICES);
                // 2. 获取 List 第一个元素（强转为 Map，对应JSON对象）
                Map<String, Object> firstChoice = choices.get(0);
                // 3. 用 get("message") 获取 message 的值，再强转为 Map（对应嵌套JSON对象）
                Map<String, Object> messageMap = (Map<String, Object>) firstChoice.get(JSON_RESPONSE_MESSAGE);
                QwenResponse modelResponse = new QwenResponse();
                modelResponse.setCode(RagReturnCode.SUCCESS.getCode());
                modelResponse.setModelResponse(messageMap.get(CONTENT).toString());
                modelResponse.setMsg(successMsg);
                List<String> qa = new ArrayList<>();
                qa.add(qwen.getQuestion());
                qa.add(messageMap.get(CONTENT).toString());
                modelResponse.setQa(qa);
                return modelResponse;
            } else {
                // 非2xx响应：返回错误结果（补全这部分）
                QwenResponse errorResponse = new QwenResponse();
                errorResponse.setCode(response.getStatusCodeValue());
                errorResponse.setMsg(apiFail + response.getStatusCodeValue());
                errorResponse.setModelResponse("");
                errorResponse.setQa(new ArrayList<>());
                return errorResponse; // 关键：这里必须返回
            }
        } catch (Exception e) {
            QwenResponse errorResponse = new QwenResponse();
            errorResponse.setCode(RagReturnCode.FAIL.getCode());
            errorResponse.setMsg(apiException + e.getMessage());
            errorResponse.setModelResponse("");
            errorResponse.setQa(new ArrayList<>());
            return errorResponse;
        }
    }

    //把文档分块转成字符串，并加上提示词
    public String documindToString(List<String> docuMinds) {
        if (docuMinds.isEmpty()) {
            return emptyDoc;
        }
        StringBuilder docuMindStr = new StringBuilder();
        docuMindStr.append(systemPrefix);
        docuMindStr.append(startMark);
        int i = 1;
        for (String docuMind : docuMinds) {
            docuMindStr.append("文档").append(i).append(":").append(docuMind).append("\n");
            i += 1;
        }
        docuMindStr.append(endMark);
        return docuMindStr.toString();
    }


    //整理历史问答格式:
    //由于后端到api的格式如果要传历史问答的话是：
//    messages：[
//    {参考文档}
//    {用户问题1}
//    { api回答1}
//    {用户问题2}
//    { api回答2}
//    {用户最新问题}
//            ]
    public List<Map<String, String>> historyAdd(List<List<String>> historys) {
        List<Map<String, String>> historyMapList = new ArrayList<>();
        String roleValue = ROLE_USER;
        for (List<String> history : historys) {
            for (String his : history) {
                Map<String, String> historyMap = new HashMap<>();
                historyMap.put(ROLE, roleValue);
                historyMap.put(CONTENT, his);
                if (roleValue.equals(ROLE_USER)) {
                    roleValue = ROLE_ASSISTANT;
                } else {
                    roleValue = ROLE_USER;
                }
                historyMapList.add(historyMap);
            }
        }
        return historyMapList;
    }
}
