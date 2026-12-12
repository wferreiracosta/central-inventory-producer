# 02A — Validar ajustes antes de publicar

**Prioridade:** alta. **Dependência:** 01. **Paralelo com:** 02B.

## Evidência

OperationRequest verifica apenas nulidade. SKU vazio e quantidade negativa passam por essa camada. GlobalExceptionHandler só cobre MethodArgumentNotValidException, então JSON malformado, tipos inválidos e operações desconhecidas não seguem o mesmo formato de erro.

## Trabalho

- Rejeite SKU vazio ou composto apenas de espaços, preservando o valor recebido para SKUs válidos. Rejeite quantidade negativa. Confirme com as regras existentes se CREATE aceita zero e se INCREMENT/DECREMENT exigem quantidade positiva. Na ausência de confirmação, preserve zero e registre a decisão pendente.
- Trate HttpMessageNotReadableException com HTTP 400 e o formato ValidationError. Identifique o campo quando o erro de mapeamento fornecer um caminho confiável. Use mensagem genérica para JSON malformado e corpo ausente. Preserve as mensagens dos campos nulos.
- Atualize as anotações OpenAPI dos DTOs e da resposta 400. Use testes MVC com InventoryUseCase mockado para demonstrar que entradas inválidas não alcançam a publicação.

## Aceite

- Testes cobrem campos ausentes, SKU em branco, quantidade negativa, tipo incompatível, enum desconhecido e corpo malformado. Quando aplicável, cubra a decisão sobre zero.
- Resposta 400 mantém status, message, timestamp e errors e não inclui mensagens internas do parser.
- A validação não muda a chave Kafka, a forma do JSON ou os nomes create, increment e decrement.
