package br.com.guimri.aws_textract_springboot.service;

import br.com.guimri.aws_textract_springboot.dto.OcrResponse;
import br.com.guimri.aws_textract_springboot.exception.InvalidFileException;
import br.com.guimri.aws_textract_springboot.validation.DocumentValidator;
import br.com.guimri.aws_textract_springboot.validation.TestFiles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.services.textract.TextractClient;
import software.amazon.awssdk.services.textract.model.Block;
import software.amazon.awssdk.services.textract.model.BlockType;
import software.amazon.awssdk.services.textract.model.DetectDocumentTextRequest;
import software.amazon.awssdk.services.textract.model.DetectDocumentTextResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TextractServiceTest {

    @Mock
    private TextractClient textractClient;

    private TextractService service;

    @BeforeEach
    void setUp() {
        service = new TextractService(textractClient, new DocumentValidator());
    }

    @Test
    @DisplayName("devolve só os blocos LINE, na ordem em que o Textract os retorna")
    void returnsOnlyLineBlocksInOrder() throws Exception {
        when(textractClient.detectDocumentText(any(DetectDocumentTextRequest.class))).thenReturn(response(
                block(BlockType.PAGE, null),
                block(BlockType.LINE, "GROCERY"),
                block(BlockType.WORD, "GROCERY"),
                block(BlockType.LINE, "TOTAL 0.10")
        ));

        OcrResponse result = service.extractText(jpeg());

        assertThat(result.lines()).containsExactly("GROCERY", "TOTAL 0.10");
        assertThat(result.fullText()).isEqualTo("GROCERY\nTOTAL 0.10");
        assertThat(result.lineCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("envia ao Textract exatamente os bytes do arquivo recebido")
    void sendsFileBytesToTextract() throws Exception {
        when(textractClient.detectDocumentText(any(DetectDocumentTextRequest.class))).thenReturn(response());

        service.extractText(jpeg());

        ArgumentCaptor<DetectDocumentTextRequest> request = ArgumentCaptor.forClass(DetectDocumentTextRequest.class);
        verify(textractClient).detectDocumentText(request.capture());
        assertThat(request.getValue().document().bytes().asByteArray()).isEqualTo(TestFiles.JPEG);
    }

    @Test
    @DisplayName("documento sem texto gera resposta vazia, não erro")
    void documentWithoutTextReturnsEmptyResponse() throws Exception {
        when(textractClient.detectDocumentText(any(DetectDocumentTextRequest.class)))
                .thenReturn(response(block(BlockType.PAGE, null)));

        OcrResponse result = service.extractText(jpeg());

        assertThat(result.lines()).isEmpty();
        assertThat(result.fullText()).isEmpty();
        assertThat(result.lineCount()).isZero();
    }

    @Test
    @DisplayName("arquivo inválido é recusado antes de chamar a AWS")
    void invalidFileNeverReachesTextract() {
        MockMultipartFile text = new MockMultipartFile("file", "nota.jpg", "image/jpeg", "texto".getBytes());

        assertThatThrownBy(() -> service.extractText(text)).isInstanceOf(InvalidFileException.class);
        verify(textractClient, never()).detectDocumentText(any(DetectDocumentTextRequest.class));
    }

    private static MockMultipartFile jpeg() {
        return new MockMultipartFile("file", "nota.jpg", "image/jpeg", TestFiles.JPEG);
    }

    private static DetectDocumentTextResponse response(Block... blocks) {
        return DetectDocumentTextResponse.builder().blocks(blocks).build();
    }

    private static Block block(BlockType type, String text) {
        return Block.builder().blockType(type).text(text).build();
    }
}
