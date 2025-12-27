package com.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;

//@EntityScan是指定jpa实体扫描位置的
@EntityScan({"com.rag.ragweb.pojo", "com.itheima.ragcommon.pojo"})
@SpringBootApplication(scanBasePackages = {"com.rag.ragweb", "com.itheima.ragcommon"})
public class RagWebApplication {
    public static void main(String[] args) {
        SpringApplication.run(RagWebApplication.class, args);

    }


}
