package com.rag.ragweb.dto;


import lombok.Data;

@Data
public class QueryParamBydocumentId {
    private Long documentId;
    private String userQuestion;
}
