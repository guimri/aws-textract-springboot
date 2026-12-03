package br.com.guimri.aws_textract_springboot.controller;

import br.com.guimri.aws_textract_springboot.service.TextractService;
import br.com.guimri.aws_textract_springboot.validation.DocumentValidator;
import br.com.guimri.aws_textract_springboot.validation.TestFiles;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.textract.TextractClient;
import software.amazon.awssdk.services.textract.model.Block;
import software.amazon.awssdk.services.textract.model.BlockType;
import software.amazon.awssdk.services.textract.model.DetectDocumentTextRequest;
import software.amazon.awssdk.services.textract.model.DetectDocumentTextResponse;
import software.amazon.awssdk.services.textract.model.TextractException;
import software.amazon.awssdk.services.textract.model.UnsupportedDocumentException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa a API pela camada HTTP com o serviço e o validador reais;
 * só o cliente da AWS é simulado, então os testes não precisam de conta nem credenciais.
 */
@WebMvcTest(OcrController.class)
@Import({TextractService.class, DocumentValidator.class})
class OcrControllerTest {

    private static final String URL = "/api/v1/ocr/process-image";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TextractClient textractClient;

    @Test
    @DisplayName("200: devolve o texto extraído em linhas")
    void returnsExtractedText() throws Exception {
        when(textractClient.detectDocumentText(any(DetectDocumentTextRequest.class))).thenReturn(
                DetectDocumentTextResponse.builder().blocks(
                        Block.builder().blockType(BlockType.LINE).text("GROCERY").build(),
                        Block.builder().blockType(BlockType.LINE).text("BALANCE 0.10").build()
                ).build());

        mockMvc.perform(multipart(URL).file(jpeg()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.fullText").value("GROCERY\nBALANCE 0.10"))
                .andExpect(jsonPath("$.lines[0]").value("GROCERY"))
                .andExpect(jsonPath("$.lines[1]").value("BALANCE 0.10"))
                .andExpect(jsonPath("$.lineCount").value(2));
    }

    @Test
    @DisplayName("400: requisição sem o campo file")
    void rejectsRequestWithoutFile() throws Exception {
        mockMvc.perform(multipart(URL))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Arquivo ausente"));
    }

    @Test
    @DisplayName("400: arquivo vazio não chega à AWS")
    void rejectsEmptyFile() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "nota.jpg", "image/jpeg", new byte[0]);

        mockMvc.perform(multipart(URL).file(empty))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Arquivo inválido"))
                .andExpect(jsonPath("$.detail").value(containsString("vazio")));

        verify(textractClient, never()).detectDocumentText(any(DetectDocumentTextRequest.class));
    }

    @Test
    @DisplayName("400: texto enviado como image/jpeg é recusado pelo conteúdo")
    void rejectsSpoofedContentType() throws Exception {
        MockMultipartFile fake = new MockMultipartFile("file", "nota.jpg", "image/jpeg", "não sou imagem".getBytes());

        mockMvc.perform(multipart(URL).file(fake))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("Formato não suportado")));

        verify(textractClient, never()).detectDocumentText(any(DetectDocumentTextRequest.class));
    }

    @Test
    @DisplayName("422: o Textract não consegue ler o documento")
    void mapsUnreadableDocument() throws Exception {
        when(textractClient.detectDocumentText(any(DetectDocumentTextRequest.class))).thenThrow(
                UnsupportedDocumentException.builder()
                        .statusCode(400)
                        .awsErrorDetails(AwsErrorDetails.builder().errorCode("UnsupportedDocumentException").build())
                        .build());

        mockMvc.perform(multipart(URL).file(jpeg()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Documento ilegível"));
    }

    @Test
    @DisplayName("502: erro da AWS não expõe detalhes internos")
    void mapsAwsServiceErrorWithoutLeakingDetails() throws Exception {
        when(textractClient.detectDocumentText(any(DetectDocumentTextRequest.class))).thenThrow(
                TextractException.builder()
                        .statusCode(403)
                        .message("User arn:aws:iam::123456789012:user/dev is not authorized")
                        .build());

        mockMvc.perform(multipart(URL).file(jpeg()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Falha no Amazon Textract"))
                .andExpect(content().string(not(containsString("arn:aws"))));
    }

    @Test
    @DisplayName("503: sem credenciais ou sem conexão com a AWS")
    void mapsMissingCredentials() throws Exception {
        when(textractClient.detectDocumentText(any(DetectDocumentTextRequest.class)))
                .thenThrow(SdkClientException.create("Unable to load credentials from any of the providers"));

        mockMvc.perform(multipart(URL).file(jpeg()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Serviço de OCR indisponível"))
                .andExpect(content().string(not(containsString("credentials"))));
    }

    private static MockMultipartFile jpeg() {
        return new MockMultipartFile("file", "nota.jpg", "image/jpeg", TestFiles.JPEG);
    }
}
