package com.itheima.ragcommon;

import lombok.Data;

import java.util.List;

//传给qwen的问题
@Data
public class QwenQuestion {
    private List<List<String>> history;
    private String question;
    private List<String> docuMind;

}
