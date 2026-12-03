package br.com.guimri.aws_textract_springboot.validation;

import br.com.guimri.aws_textract_springboot.exception.InvalidFileException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentValidatorTest {

    private final DocumentValidator validator = new DocumentValidator();

    static Stream<Arguments> supportedFormats() {
        return Stream.of(
                Arguments.of("JPEG", TestFiles.JPEG),
                Arguments.of("PNG", TestFiles.PNG),
                Arguments.of("PDF", TestFiles.PDF),
                Arguments.of("TIFF little-endian", TestFiles.TIFF_LE),
                Arguments.of("TIFF big-endian", TestFiles.TIFF_BE)
        );
    }

    @ParameterizedTest(name = "aceita {0}")
    @MethodSource("supportedFormats")
    void acceptsSupportedFormats(String format, byte[] content) {
        assertThatCode(() -> validator.validate(content)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("recusa arquivo vazio")
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> validator.validate(new byte[0]))
                .isInstanceOf(InvalidFileException.class)
                .hasMessage(DocumentValidator.EMPTY_FILE);
    }

    @Test
    @DisplayName("recusa conteúdo nulo")
    void rejectsNullContent() {
        assertThatThrownBy(() -> validator.validate(null))
                .isInstanceOf(InvalidFileException.class)
                .hasMessage(DocumentValidator.EMPTY_FILE);
    }

    @Test
    @DisplayName("recusa texto com extensão de imagem: vale o conteúdo, não o nome")
    void rejectsTextFile() {
        byte[] content = "isto não é uma imagem".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(InvalidFileException.class)
                .hasMessage(DocumentValidator.UNSUPPORTED_FORMAT);
    }

    @Test
    @DisplayName("recusa arquivo menor que a assinatura completa")
    void rejectsTruncatedSignature() {
        byte[] content = {(byte) 0xFF, (byte) 0xD8};

        assertThatThrownBy(() -> validator.validate(content))
                .isInstanceOf(InvalidFileException.class)
                .hasMessage(DocumentValidator.UNSUPPORTED_FORMAT);
    }
}
