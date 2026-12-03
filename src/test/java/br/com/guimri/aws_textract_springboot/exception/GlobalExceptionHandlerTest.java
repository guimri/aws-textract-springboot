package br.com.guimri.aws_textract_springboot.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    // O limite de upload é aplicado pelo servidor antes do controller, por isso é testado direto no handler.
    @Test
    @DisplayName("413: arquivo acima do limite de upload")
    void mapsUploadAboveLimit() {
        ProblemDetail problem = handler.handleTooLarge(new MaxUploadSizeExceededException(10 * 1024 * 1024));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE.value());
        assertThat(problem.getDetail()).contains("10 MB");
    }
}
