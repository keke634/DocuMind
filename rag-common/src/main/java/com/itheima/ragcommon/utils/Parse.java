package com.itheima.ragcommon.utils;


import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;


//文档解析成纯文本功能
@Component
public class Parse {
    //判断文件需要调用那个解析方法
    public String parseMethod(InputStream inputStream, String fileSuffix) {
        if (inputStream == null) {
            throw new IllegalArgumentException("文件输入流不能为空");
        }
        if (fileSuffix == null || fileSuffix.isEmpty()) {
            throw new IllegalArgumentException("该文件后缀名无效");
        }
        try {
            String text = switch (fileSuffix) {
                case "txt" -> parseTxt(inputStream);
                case "pdf" -> parsePdf(inputStream);
                case "docx" -> parseDocx(inputStream);
                case "doc" -> parseDoc(inputStream);
                default -> throw new IllegalArgumentException("不支持的文件格式");
            };
            return clean(text);
        } catch (IOException e) {
            throw new IllegalArgumentException("解析失败:" + e.getMessage());
        }
    }

    //去除text中的连续空格和首尾空格
    public String clean(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        //.replaceAll()是正则表达是匹配,“ +”是代表多个空格
        String cleanText1 = text.replaceAll(" +", " ");
        String cleanText = cleanText1
                //1.处理pdf特殊空格
                .replaceAll("[\\u3000\\u00A0]", " ")//全角/不间断空格→普通空格
                //2.处理windows换行和tab
                .replaceAll("\\r\\n", "\n")
                .replaceAll("\\t", " ")
                //3.处理pdf特殊换行符,换页符
                .replaceAll("[\\u2028\\u2029\\f]", "\n")
                //4.处理空格和换行的混合
                //换行前面有空格时
                .replaceAll("\\s+\\n}", "\n")
                //换行后面有空格时
                .replaceAll("\\n\\s+", "\n")
                //换行前后都有空格时
                .replaceAll("\\s+\\n\\s+", "\n")
                //5.处理连续换行和连续空格
                .replaceAll("\\n{2,}", "\n")
                .replaceAll(" +", " ");
        // 去除首尾空格
        return cleanText.trim();
    }

    //解析txt
    public String parseTxt(InputStream inputStream) throws IOException {
        try (Scanner scanner = new Scanner(inputStream, StandardCharsets.UTF_8)) {
            // useDelimiter：设置Scanner的分隔符（注：你写的userDelimiter是拼写错误）
            // \\A 是正则表达式，代表「输入流的起始位置」
            // 将分隔符设为起始位置后，Scanner会把“从开头到流结束的所有内容”视为一个完整块，因此能一次性读取全部文本
            scanner.useDelimiter("\\A");
            // hasNext()：判断是否存在「符合分隔符规则的下一个内容块」（这里就是判断流是否有内容）
            // next()：读取这个完整的内容块（因分隔符是\\A，所以读取流的全部内容）
            // 三元运算符：有内容则返回读取的字符串，无内容则返回空串（避免返回null）
            return scanner.hasNext() ? scanner.next() : "";
        }
    }

    //解析pdf
    public String parsePdf(InputStream inputStream) throws IOException {
        try (PDDocument pdfDoc = PDDocument.load(inputStream)) {
//            这个是pdf的文本提取器
            PDFTextStripper stripper = new PDFTextStripper();
            System.out.println(stripper.getText(pdfDoc).length());
            return stripper.getText(pdfDoc);
        } catch (IOException e) {
            throw new IOException("PDF解析失败:" + e.getMessage());
        }
    }

    //解析docx
    public String parseDocx(InputStream inputStream) throws IOException {
        try (XWPFDocument docxDoc = new XWPFDocument(inputStream)) {
            //创建docx的文件读取器
            XWPFWordExtractor extractor = new XWPFWordExtractor(docxDoc);
            try {
                return extractor.getText();
            } finally {
                extractor.close();
            }
        } catch (IOException e) {
            throw new IOException("docx解析失败：" + e.getMessage());
        }
    }

    //解析doc
    public String parseDoc(InputStream inputStream) throws IOException {
        try (HWPFDocument docxDoc = new HWPFDocument(inputStream)) {
            WordExtractor extractor = new WordExtractor(docxDoc);
            return extractor.getText();
        } catch (IOException e) {
            throw new IOException("docx解析失败：" + e.getMessage());
        }
    }
}