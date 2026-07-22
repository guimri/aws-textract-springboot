package br.com.guimri.aws_textract_springboot.service;

import br.com.guimri.aws_textract_springboot.dto.OcrResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.textract.TextractClient;
import software.amazon.awssdk.services.textract.model.*;

import java.io.IOException;
import java.util.List;


//Responsibility: execute OCR

@Service
public class TextractService {

    private final TextractClient textractClient;

    public TextractService(TextractClient textractClient) {
        this.textractClient = textractClient;
    }

    public OcrResponse extractText(MultipartFile file) throws IOException {

        byte[] imageBytes = file.getBytes();
        SdkBytes sdkBytes = SdkBytes.fromByteArray(imageBytes);

        Document document = Document.builder()
                .bytes(sdkBytes)
                .build();

        DetectDocumentTextRequest request =
                DetectDocumentTextRequest.builder()
                        .document(document)
                        .build();

        DetectDocumentTextResponse response =
                textractClient.detectDocumentText(request);

        List<String> lines = response.blocks()
                .stream()
                .filter(block -> block.blockType() == BlockType.LINE)
                .map(block -> block.text())
                .toList();

        String fulltext = String.join("\n", lines);

        return new OcrResponse (
                fulltext,
                lines,
                lines.size()
        );
    }

}
