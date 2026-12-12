# 02C — Aplicar o resultado do Kafka ao contrato HTTP

**Prioridade:** crítica. **Dependências:** 02A e 02B.

## Evidência

InventoryService transforma falha assíncrona em OperationResponse(false, ex.getLocalizedMessage()). InventoryController fixa HTTP 202, inclusive nesse caso. Falhas síncronas da chamada send seguem outro caminho. InventoryProducerPort expõe SendResult do Spring Kafka à aplicação. InventoryProducerAdapter escreve em System.out.

## Trabalho

- Desacople a porta de SendResult com CompletableFuture<Void> se basta sinalizar confirmação. Preserve tópico, chave, serialização e metadados consumidos pelo serviço vizinho. Encaminhe falhas síncronas e assíncronas com uma classificação comum, preservando a causa para diagnóstico interno.
- Preserve 202 e o corpo de sucesso existente após confirmação de publicação. Mapeie indisponibilidade transitória para 503, prazo expirado para 504 e falha interna inesperada para 500. Mantenha sent, errorMessage e timestamp nas respostas de falha de publicação, com texto público estável. Registre a mudança observável de status no README e no OpenAPI.
- Configure prazos finitos para bloqueio em send, entrega pelo produtor e processamento assíncrono HTTP. Documente a relação entre esses prazos. Verifique explicitamente a configuração efetiva de acks e idempotência do produtor e mantenha as tentativas internas do Kafka dentro do prazo de entrega. Um timeout HTTP pode deixar o resultado do envio indeterminado.
- Remova o println e o log de sucesso com o payload completo. Reserve a configuração de métricas para 03.

## Aceite

- Teste MVC com future controlado demonstra que 202 só é concluído depois da confirmação. Casos de falha síncrona, falha futura e timeout comprovam status, corpo e ausência de mensagens internas.
- Testes confirmam 400 para entrada inválida e Kafka embarcado mantém chave, payload, tópico e operações. Documente que 202 confirma publicação e que o consumer aplica o ajuste em outro momento.
- Nenhum retry no serviço reapresenta a operação após falha ou timeout. Clientes precisam considerar a possibilidade de uma publicação tardia antes de repetir.
