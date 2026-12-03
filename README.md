# API de OCR com Amazon Textract

[![CI](https://github.com/guimri/aws-textract-springboot/actions/workflows/ci.yml/badge.svg)](https://github.com/guimri/aws-textract-springboot/actions/workflows/ci.yml)

API REST em Spring Boot que recebe a imagem ou o PDF de um documento (nota fiscal, recibo, formulário) e devolve o texto
extraído pelo [Amazon Textract](https://aws.amazon.com/textract/), linha por linha.

Projeto do bootcamp Nublify × DIO.

**Stack:** Java 21 · Spring Boot 4 · AWS SDK for Java 2 · JUnit 5 · Mockito · GitHub Actions

## Endpoint

`POST /api/v1/ocr/process-image` — formulário `multipart/form-data` com o documento no campo `file`.

```bash
curl -F "file=@images/notafiscal.jpg" http://localhost:8080/api/v1/ocr/process-image
```

Formato da resposta (valores ilustrativos):

```json
{
  "fullText": "GROCERY\nREFRIG/FROZEN\nPRODUCE",
  "lines": ["GROCERY", "REFRIG/FROZEN", "PRODUCE"],
  "lineCount": 3
}
```

### Regras e erros

O arquivo é conferido **antes** de chamar a AWS: o formato é identificado pela assinatura dos primeiros bytes
(não pela extensão nem pelo `Content-Type`), então um arquivo inválido não gera custo no Textract.
A API usa a chamada síncrona `DetectDocumentText`, que lê PDF e TIFF de uma página só.

| Situação | Status |
|---|---|
| Texto extraído | `200 OK` |
| Campo `file` ausente, arquivo vazio ou fora de JPEG, PNG, TIFF e PDF | `400 Bad Request` |
| Arquivo acima de 10 MB (limite do Textract síncrono) | `413 Content Too Large` |
| O Textract não consegue ler o documento | `422 Unprocessable Content` |
| A AWS recusa a requisição (permissão, cota) | `502 Bad Gateway` |
| Sem credenciais ou sem conexão com a AWS | `503 Service Unavailable` |

Os erros seguem o formato [Problem Details (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457). Mensagens internas
da AWS (ARNs, nomes de usuário IAM) ficam só no log e não aparecem na resposta.

## Testes

```bash
./mvnw test
```

Os testes **não precisam de conta na AWS**: o `TextractClient` é simulado com Mockito, e o resto (controller,
serviço, validação e tratamento de erros) roda de verdade. Cobrem:

- os formatos aceitos e recusados pela assinatura do arquivo, inclusive texto enviado como `image/jpeg`;
- a extração (só blocos `LINE`, na ordem original) e os bytes enviados ao Textract;
- cada status HTTP da tabela acima, e que detalhes da AWS não vazam na resposta.

O GitHub Actions roda a suíte a cada push.

## Rodar com a AWS

Requer Java 21 e uma conta AWS com permissão `textract:DetectDocumentText`. As credenciais vêm da
[cadeia padrão do SDK](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/credentials-chain.html)
(`aws configure`, variáveis `AWS_ACCESS_KEY_ID`/`AWS_SECRET_ACCESS_KEY` ou perfil SSO) e nunca ficam no código.

```bash
export AWS_REGION=us-east-1   # opcional; us-east-1 é o padrão
./mvnw spring-boot:run
```

## Estrutura

```
config/TextractConfig        cliente do Textract (região configurável)
controller/OcrController     endpoint REST
service/TextractService      chamada ao Textract e montagem da resposta
validation/DocumentValidator conferência do arquivo pela assinatura
exception/                   tratamento de erros (Problem Details)
```
