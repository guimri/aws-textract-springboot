package br.com.guimri.aws_textract_springboot.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.textract.model.BadDocumentException;
import software.amazon.awssdk.services.textract.model.DocumentTooLargeException;
import software.amazon.awssdk.services.textract.model.UnsupportedDocumentException;

/**
 * Converte os erros em respostas no formato Problem Details (RFC 9457).
 * Detalhes internos da AWS vão só para o log, nunca para o cliente.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidFileException.class)
    public ProblemDetail handleInvalidFile(InvalidFileException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Arquivo inválido", ex.getMessage());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ProblemDetail handleMissingFile(MissingServletRequestPartException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Arquivo ausente",
                "Envie o documento no campo '" + ex.getRequestPartName() + "' de um formulário multipart.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail handleTooLarge(MaxUploadSizeExceededException ex) {
        return problem(HttpStatus.CONTENT_TOO_LARGE, "Arquivo grande demais",
                "O documento deve ter no máximo 10 MB.");
    }

    @ExceptionHandler({UnsupportedDocumentException.class, BadDocumentException.class, DocumentTooLargeException.class})
    public ProblemDetail handleUnreadableDocument(AwsServiceException ex) {
        log.info("Textract recusou o documento: {}", ex.awsErrorDetails().errorCode());
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Documento ilegível",
                "O Textract não conseguiu ler este documento. Confira se a imagem está nítida e se o PDF tem uma página só.");
    }

    @ExceptionHandler(AwsServiceException.class)
    public ProblemDetail handleAwsError(AwsServiceException ex) {
        log.error("Erro do Amazon Textract (HTTP {}): {}", ex.statusCode(), ex.getMessage());
        return problem(HttpStatus.BAD_GATEWAY, "Falha no Amazon Textract",
                "O serviço de OCR recusou a requisição. Tente novamente mais tarde.");
    }

    @ExceptionHandler(SdkClientException.class)
    public ProblemDetail handleAwsUnavailable(SdkClientException ex) {
        log.error("Não foi possível chamar a AWS: {}", ex.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Serviço de OCR indisponível",
                "Não foi possível conectar ao Amazon Textract. Tente novamente mais tarde.");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
