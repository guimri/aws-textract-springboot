package br.com.guimri.aws_textract_springboot.service;

import br.com.guimri.aws_textract_springboot.dto.OcrResponse;
import br.com.guimri.aws_textract_springboot.validation.DocumentValidator;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.textract.TextractClient;
import software.amazon.awssdk.services.textract.model.Block;
import software.amazon.awssdk.services.textract.model.BlockType;
import software.amazon.awssdk.services.textract.model.DetectDocumentTextRequest;
import software.amazon.awssdk.services.textract.model.DetectDocumentTextResponse;
import software.amazon.awssdk.services.textract.model.Document;

import java.io.IOException;
import java.util.List;

@Service
public class TextractService {

    private final TextractClient textractClient;
    private final DocumentValidator documentValidator;

    public TextractService(TextractClient textractClient, DocumentValidator documentValidator) {
        this.textractClient = textractClient;
        this.documentValidator = documentValidator;
    }

    public OcrResponse extractText(MultipartFile file) throws IOException {
        byte[] content = file.getBytes();
        documentValidator.validate(content);

        DetectDocumentTextRequest request = DetectDocumentTextRequest.builder()
                .document(Document.builder().bytes(SdkBytes.fromByteArray(content)).build())
                .build();

        DetectDocumentTextResponse response = textractClient.detectDocumentText(request);

        List<String> lines = response.blocks().stream()
                .filter(block -> block.blockType() == BlockType.LINE)
                .map(Block::text)
                .toList();

        return new OcrResponse(String.join("\n", lines), lines, lines.size());
    }
}
