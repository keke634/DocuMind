//package com.itheima.ragcommon.utils;
//
//import jakarta.persistence.AttributeConverter;
//import jakarta.persistence.Converter;
//import lombok.extern.slf4j.Slf4j;
//import org.postgresql.util.PGobject;
//import org.springframework.stereotype.Component;
//
//import java.sql.SQLException;
//
//
//@Slf4j
//@Component
/// /这个是激活转换器的设置
//@Converter(autoApply = true)
////把string转换成jsonb格式,继承了jpa的属性转换器AttributeConverter<String, PGobject>,这里就代表把String转成pgobject类型的
//public class Jsonb implements AttributeConverter<String, PGobject> {
//    //PGobject类型是PostgreSQL驱动中用来封装PostgreSQL特有类型的，例如这里的jsonb
//    @Override
//    public PGobject convertToDatabaseColumn(String s) {
//        log.info("转换器启动");
//        if (s == null) {
//            return null;
//        }
//        PGobject pgObject = new PGobject();
//        try {
//            //设置这个里面的值要按jsonb的格式来解析
//            pgObject.setType("jsonb");
//            pgObject.setValue(s);
//        } catch (SQLException e) {
//            throw new RuntimeException("自定义类型转换失败:{}", e);
//        }
//        return pgObject;
//    }
//
//    //这里是数据库到java的类型转换
//    @Override
//    public String convertToEntityAttribute(PGobject pgObject) {
//        return pgObject == null ? null : pgObject.getValue();
//    }
//}
