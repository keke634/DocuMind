package com.itheima.ragcommon.utils;

import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.TypeReference;
import com.itheima.ragcommon.QwenQuestion;
import com.itheima.ragcommon.QwenResponse;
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
    @Autowired
    private RestTemplate restTemplate;

    @Value("${spring.zhipu.api.key}")
    private String zhiPuKey;

    @Value("${spring.zhipu.api.url}")
    private String zhiPuUrl;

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
        docuMend.put("role", "system");
        docuMend.put("content", documindToString(qwen.getDocuMind()));
        messages.add(docuMend);
        List<List<String>> historys = qwen.getHistory();
        //历史问答
        if (historys != null && !historys.isEmpty()) {
            List<Map<String, String>> historyMapList = historyAdd(historys);
            messages.addAll(historyMapList);
        }
        //用户的问题
        Map<String, String> userQuestion = new HashMap<>();
        userQuestion.put("role", "user");
        userQuestion.put("content", qwen.getQuestion());
        messages.add(userQuestion);
        //构造一个json格式的请求
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", "glm-4-flash");
        requestBody.put("messages", messages);
        requestBody.put("temperature", 0.7);
        requestBody.put("max_tokens", 2048);
        requestBody.put("stream", false);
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
                List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
                // 2. 获取 List 第一个元素（强转为 Map，对应JSON对象）
                Map<String, Object> firstChoice = choices.get(0);
                // 3. 用 get("message") 获取 message 的值，再强转为 Map（对应嵌套JSON对象）
                Map<String, Object> messageMap = (Map<String, Object>) firstChoice.get("message");
                QwenResponse modelResponse = new QwenResponse();
                modelResponse.setCode(200);
                modelResponse.setModelResponse(messageMap.get("content").toString());
                modelResponse.setMsg("模型思考完成");
                List<String> qa = new ArrayList<>();
                qa.add(qwen.getQuestion());
                qa.add(messageMap.get("content").toString());
                modelResponse.setQa(qa);
                return modelResponse;
            } else {
                // 非2xx响应：返回错误结果（补全这部分）
                QwenResponse errorResponse = new QwenResponse();
                errorResponse.setCode(response.getStatusCodeValue());
                errorResponse.setMsg("API调用失败，响应码：" + response.getStatusCodeValue());
                errorResponse.setModelResponse("");
                errorResponse.setQa(new ArrayList<>());
                return errorResponse; // 关键：这里必须返回
            }
        } catch (Exception e) {
            QwenResponse errorResponse = new QwenResponse();
            errorResponse.setCode(500);
            errorResponse.setMsg("API调用异常：" + e.getMessage());
            errorResponse.setModelResponse("");
            errorResponse.setQa(new ArrayList<>());
            return errorResponse;
        }
    }

    //把文档分块转成字符串，并加上提示词
    public String documindToString(List<String> docuMinds) {
        if (docuMinds.isEmpty()) {
            return "无相关文档，请以现有知识库来回答此内容";
        }
        StringBuilder docuMindStr = new StringBuilder();
        docuMindStr.append("请严格按照一下文档内容来回答,不准编造信息");
        docuMindStr.append("=========参考文档开始========");
        int i = 1;
        for (String docuMind : docuMinds) {
            docuMindStr.append("文档").append(i).append(":").append(docuMind).append("\n");
            i += 1;
        }
        docuMindStr.append("=========参考文档结束========");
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
        String roleValue = "user";
        for (List<String> history : historys) {
            for (String his : history) {
                Map<String, String> historyMap = new HashMap<>();
                historyMap.put("role", roleValue);
                historyMap.put("content", his);
                if (roleValue.equals("user")) {
                    roleValue = "assistant";
                } else {
                    roleValue = "user";
                }
                historyMapList.add(historyMap);
            }
        }
        return historyMapList;
    }
}
