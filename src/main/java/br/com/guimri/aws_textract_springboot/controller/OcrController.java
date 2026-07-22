package br.com.guimri.aws_textract_springboot.controller;


import br.com.guimri.aws_textract_springboot.dto.OcrResponse;
import br.com.guimri.aws_textract_springboot.service.TextractService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

//REponsibility:

@RestController
@RequestMapping("/api/v1/ocr")
public class OcrController {

    private final TextractService textractService;

    public OcrController(TextractService textractService) {
        this.textractService = textractService;
    }

    @PostMapping("/process-image")
    public OcrResponse extract(
            @RequestParam("file") MultipartFile file
    ) throws IOException{

        return textractService.extractText(file);
    }
}



