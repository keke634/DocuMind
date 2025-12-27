package com.itheima.ragcommon;


import lombok.Data;

import java.util.List;

@Data
public class QwenResponse {
    private Integer code; //状态码
    private List<String> qa; //问答
    private String msg; //信息
    private String modelResponse; //模型回答
}
