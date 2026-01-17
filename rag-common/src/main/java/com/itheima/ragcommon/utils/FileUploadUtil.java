package com.itheima.ragcommon.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class FileUploadUtil {
    @Value("${document.storage.allowed-types}")
    private String allowType;
    @Value("${document.storage.max-size}")
    private Integer maxSize;
    @Value("${document.storage.split-sign}")
    private String splitSign;

    //获取允许的文件类型
    public Set<String> getAllowType() {
        Set<String> allowTypeSet = Arrays.stream(allowType.split(splitSign))
                .map(s -> s.trim())
                .map(s -> s.toLowerCase())
                .collect(Collectors.toSet());
        return allowTypeSet;
    }

    //获取文件的后缀
    public String getFileSuffix(String fileName) {
        //3.校验文件类型,\\.才是代表文件分割的.
        String[] fileNameParts = fileName.split("\\.");
        //文件后缀
        String fileSuffix = fileNameParts[(fileNameParts.length - 1)].toLowerCase();
        return fileSuffix;
    }

}
