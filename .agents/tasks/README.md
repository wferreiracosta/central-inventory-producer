# Plano de melhorias do Central Inventory Producer

Escopo deste plano: o producer Java 17/Spring Boot, a API POST /api/inventory/adjust e a publicação em Kafka. O checkout vizinho do consumer foi consultado como referência de compatibilidade. As mudanças propostas ainda precisam ser implementadas.

| Bloco | Tarefas | Condição para iniciar |
| --- | --- | --- |
| 01 · Base | [01 — Build e testes](01-build-e-testes.md) | Imediata |
| 02 · Contrato e publicação | [02A — Validação HTTP](02a-validacao-http.md), [02B — Broker local](02b-broker-local.md), [02C — Resultado da publicação](02c-resultado-publicacao.md) | 01 integrada. Rode 02A e 02B em paralelo. Rode 02C depois de integrar ambas. |
| 03 · Operação | [03 — Métricas, logs e documentação](03-operacao.md) | 02C integrada |
| 04 · Evolução coordenada | [04 — Contrato com o consumer e duplicatas](04-contrato-consumer.md) | Pode ser analisada após 02C. Mudanças de contrato dependem das decisões registradas na tarefa. |

## Instruções para o orquestrador

1. Entregue a cada agente este índice, o arquivo da tarefa e os resultados das dependências. Use a mesma revisão integrada como base para tarefas paralelas, com uma worktree para cada uma.
2. Peça um relatório com arquivos alterados, comandos e resultados, decisões de contrato e bloqueios. Uma tarefa sem evidência de verificação permanece pendente. Se uma dependência estiver bloqueada, continue apenas as tarefas independentes.
3. Antes de integrar, confira o escopo dos diffs. Depois de integrar cada rodada, execute `./mvnw verify` ou `.\mvnw.cmd verify` na raiz. Para 02B, valide também o smoke test do Compose.
4. Preserve o tópico padrão, a chave Kafka por SKU e o JSON atual enquanto não houver migração coordenada. Use broker local ou embarcado para testes. A tarefa 04 descreve quais decisões envolvendo clientes e consumer exigem coordenação.
