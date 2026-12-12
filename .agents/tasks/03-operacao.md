# 03 — Instrumentar e documentar o fluxo de publicação

**Prioridade:** média. **Dependência:** 02C.

## Trabalho

- Instrumente duração e quantidade de tentativas de publicação com resultado de cardinalidade finita (sucesso, indisponibilidade, timeout, falha interna). Conte cada tentativa uma vez, inclusive quando a chamada send falhar antes de retornar o future. Declare se a métrica mede o resultado HTTP ou a confirmação do Kafka quando os dois divergem.
- Registre falhas com nível adequado, causa interna e identificador de correlação se já disponível. Evite payload, SKU e mensagens de exceção como rótulos de métricas. Se usar Actuator/Micrometer, limite a exposição aos endpoints necessários e mantenha liveness independente da disponibilidade do Kafka.
- Alinhe README e OpenAPI com a API entregue. Inclua exemplo de JSON válido, comandos do wrapper, resposta booleana e exemplos de 400/503/504. Documente como verificar publicação no ambiente local.

## Aceite

- Testes verificam os contadores e a duração com pelo menos uma publicação bem-sucedida e uma falha, sem contagem dupla.
- Uma execução local demonstra a leitura das métricas e a saída de log de falha. O README contém um fluxo reproduzível do startup até a verificação do evento e explica que 202 confirma a publicação.
