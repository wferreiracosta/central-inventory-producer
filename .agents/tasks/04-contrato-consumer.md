# 04 — Documentar a compatibilidade com o consumer e decidir sobre duplicatas

**Prioridade:** média. **Dependência:** 02C. **Entrega inicial:** investigação e proposta versionada. A implementação de migrações depende de decisão dos responsáveis pelos serviços.

## Evidência

O producer publica EventDTO com sku String e usa esse valor como chave. O consumer no checkout vizinho declara sku Long e usa JsonDeserializer com EventDTO local. Seu comportamento efetivo para coerção de SKU e leitura das operações depende do deserializador em uso. Repetir um POST após um timeout pode gerar dois eventos. A idempotência interna do Kafka não deduplica requisições HTTP independentes.

## Trabalho

- Teste o contrato atual com mensagens geradas pelo producer e lidas pelo deserializador efetivo do consumer. Cubra SKU numérico, alfanumérico e com zeros à esquerda, e as três operações. Registre o JSON, a chave, os headers de tipo e o resultado de cada caso.
- Combine o domínio de SKU com os responsáveis. Se houver mudança, proponha uma sequência de implantação com cobertura para eventos existentes, clientes e preservação da chave de partição por SKU.
- Caso o negócio exija deduplicação de reenvios, proponha um ID estável por operação com compatibilidade retroativa, escopo e validade da chave, comportamento para a mesma chave com outro payload e deduplicação persistente junto ao ajuste no consumer. Cubra timeout com entrega tardia, requisições concorrentes e replay. Compare o custo com o requisito de negócio antes de adicionar armazenamento.

## Aceite

- Entregue uma matriz reproduzível de compatibilidade e decisões pendentes com responsáveis. Se o consumer não estiver disponível, registre a revisão e as premissas usadas, e indique quais casos ainda precisam ser executados.
- Qualquer mudança de schema, semântica de SKU ou deduplicação deve virar tarefas coordenadas nos repositórios envolvidos, com testes de coexistência e ordem de rollout definidos.
