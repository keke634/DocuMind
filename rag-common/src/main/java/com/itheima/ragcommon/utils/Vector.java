package com.itheima.ragcommon.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

//把文本转换成向量
@Component
public class Vector {
    @Autowired
    private RestTemplate restTemplate;

    //调用RestTemplate类发请求
    public List<List<Double>> uploadVector(List<String> texts) {
        //url
        String url = "http://localhost:8000/get_embedding";
        //1.设置请求头(标明数据为json)
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        //2.设置请求体(map)
        Map<String, List<String>> requestBody = new HashMap<>();
        requestBody.put("texts", texts);
        //3.打包请求头和请求体
        HttpEntity<Map<String, List<String>>> requestEntity = new HttpEntity<>(requestBody, headers);
        //4.发送请求
        ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                //这是数据返回回来的格式指定
                Map.class
        );
        Map<String, Object> responseMap = response.getBody();
        //由于java不能确定embedding里面是否都能转成List<Double>,所以这样写会标黄
        return (List<List<Double>>) responseMap.get("embeddings");
    }
}
