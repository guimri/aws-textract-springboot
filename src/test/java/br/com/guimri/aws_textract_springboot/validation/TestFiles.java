package br.com.guimri.aws_textract_springboot.validation;

/** Conteúdos mínimos com a assinatura de cada formato aceito. */
public final class TestFiles {

    public static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    public static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0x00};
    public static final byte[] PDF = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};
    public static final byte[] TIFF_LE = {'I', 'I', 0x2A, 0x00, 0x08};
    public static final byte[] TIFF_BE = {'M', 'M', 0x00, 0x2A, 0x00};

    private TestFiles() {
    }
}
