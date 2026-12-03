package br.com.guimri.aws_textract_springboot.validation;

import br.com.guimri.aws_textract_springboot.exception.InvalidFileException;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * Confere o conteúdo do arquivo antes de enviá-lo ao Textract.
 * O formato é identificado pela assinatura dos primeiros bytes, não pelo Content-Type,
 * que é informado pelo cliente e pode não corresponder ao arquivo.
 */
@Component
public class DocumentValidator {

    static final String EMPTY_FILE = "O arquivo enviado está vazio.";
    static final String UNSUPPORTED_FORMAT = "Formato não suportado. Envie uma imagem JPEG, PNG ou TIFF, ou um PDF.";

    private static final List<byte[]> SIGNATURES = List.of(
            new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF},             // JPEG
            new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}, // PNG
            new byte[]{'%', 'P', 'D', 'F', '-'},                            // PDF
            new byte[]{'I', 'I', 0x2A, 0x00},                               // TIFF little-endian
            new byte[]{'M', 'M', 0x00, 0x2A}                                // TIFF big-endian
    );

    public void validate(byte[] content) {
        if (content == null || content.length == 0) {
            throw new InvalidFileException(EMPTY_FILE);
        }
        if (SIGNATURES.stream().noneMatch(signature -> startsWith(content, signature))) {
            throw new InvalidFileException(UNSUPPORTED_FORMAT);
        }
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        return content.length >= prefix.length
                && Arrays.equals(content, 0, prefix.length, prefix, 0, prefix.length);
    }
}
