package com.itheima.ragcommon.utils;


//把纯文本分块,300字为一块

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class Blocking {
    //每一块的最大长度
    @Value("${chunk.max-length}")
    private Integer maxLength;
    //每一块重叠的长度为50，是为了一段话的语义不会戛然搁置才要重叠上一段的50
    @Value("${chunk.overlap-length}")
    private Integer overlapLength;
    //步长
    @Value("${chunk.step}")
    private Integer step;


    public List<String> chunkText(String Text) {
        ArrayList<String> chunks = new ArrayList<String>();
        if (Text.isEmpty()) {
            return chunks;
        }
        int textLength = Text.length();
        int startIndex = 0;
        //起始索引小于文本长度才能继续分块
        while (startIndex < textLength) {
            //这里是把startIndex + 300和textLength更小的数赋给结束索引，
            // 因为步长为300可能准备结束时会超过最大长度
            int endIndex = Math.min(startIndex + maxLength, textLength);
            String chunk = Text.substring(startIndex, endIndex);
            if (!chunk.isEmpty()) {
                chunks.add(cleanText(chunk));
            }
            //起始索引的位置
            startIndex += step;
        }
        return chunks;
    }

    public String cleanText(String chunk) {
        String cleanText = chunk
                .replaceAll("^\\n+|\\n+$", "")
                .replaceAll("\\n{2,}", "\n")
                .trim();
        return cleanText;
    }
}
