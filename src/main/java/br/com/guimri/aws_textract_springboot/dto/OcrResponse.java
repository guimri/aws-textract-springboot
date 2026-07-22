package br.com.guimri.aws_textract_springboot.dto;

import java.util.List;

public record OcrResponse(

        String fullText,
        List<String> lines,
        int lineCount
){
}