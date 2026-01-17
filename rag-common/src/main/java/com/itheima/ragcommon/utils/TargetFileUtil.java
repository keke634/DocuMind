package com.itheima.ragcommon.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;

@Component
@Slf4j
public class TargetFileUtil {
    public void deleteTargetFile(File targetFile) {
        if (targetFile == null || !targetFile.exists()) {
            return;
        }
        try {
            boolean deleteSuccess = targetFile.delete();
            if (deleteSuccess) {
                log.info("异常兜底:成功删除文件:{}", targetFile);
            } else {
                log.error("异常兜底:文件:{}删除失败", targetFile);
            }
        } catch (Exception e) {
            log.error("异常兜底:文件:{}删除时出错", targetFile);
        }
    }
}
