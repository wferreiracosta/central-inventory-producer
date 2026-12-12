# Compatibilidade do ajuste de estoque

Producer `b125ad9` (02C integrada), consumer `7b6d2cc4c7e161d4cd3b780af18c6937ad268680`, Java 17, Spring Kafka 3.0.12. Investigação da tarefa 04. As propostas abaixo aguardam decisão dos responsáveis.

## Resultado observado

Em `central-inventory-adjust`, o único header nos nove casos foi `__TypeId__=com.example.centralinventory.application.dto.EventDTO`. Os dois DTOs têm esse nome. O producer aceita SKU textual não vazio nem composto só de espaços. O consumer exige Long. Cada erro abaixo é uma SerializationException causada por InvalidFormatException em EventDTO["sku"], antes do listener.

| Chave UTF-8 | JSON enviado | Leitura (SKU, quantidade, operação) |
| --- | --- | --- |
| `123` | `{"sku":"123","quantity":2,"operation":"create"}` | `123, 2, CREATE` |
| `123` | `{"sku":"123","quantity":2,"operation":"increment"}` | `123, 2, INCREMENT` |
| `123` | `{"sku":"123","quantity":2,"operation":"decrement"}` | `123, 2, DECREMENT` |
| `A12` | `{"sku":"A12","quantity":2,"operation":"create"}` | Erro em `sku` |
| `A12` | `{"sku":"A12","quantity":2,"operation":"increment"}` | Erro em `sku` |
| `A12` | `{"sku":"A12","quantity":2,"operation":"decrement"}` | Erro em `sku` |
| `00123` | `{"sku":"00123","quantity":2,"operation":"create"}` | `123, 2, CREATE` |
| `00123` | `{"sku":"00123","quantity":2,"operation":"increment"}` | `123, 2, INCREMENT` |
| `00123` | `{"sku":"00123","quantity":2,"operation":"decrement"}` | `123, 2, DECREMENT` |

As três operações são reconhecidas. As chaves `123` e `00123` podem cair em partições diferentes, sem garantia de ordem entre elas. Ambas identificam o mesmo Long após a leitura. Uma confirmação de publicação HTTP não garante que o ajuste foi aplicado.

## Reprodução

Na raiz do producer, com PowerShell, Maven e JDK 17, indique o checkout limpo do consumer na revisão acima. Use JVMs separadas para evitar colisão dos DTOs. Os programas usam as classes reais dos serviços e reproduzem a seleção de chave de InventoryProducerAdapter e as propriedades JSON de application.properties. Sem broker, overrides externos, HTTP, listener ou banco. Revise esses parâmetros se mudar a revisão.

```powershell
$consumer = (Resolve-Path ../central-inventory-consumer).Path
mvn clean compile dependency:build-classpath "-Dmdep.outputFile=target/cp.txt"
mvn -f "$consumer/pom.xml" clean compile dependency:build-classpath "-Dmdep.outputFile=$PWD/target/consumer.txt"
java -cp "target/classes;$(Get-Content target/cp.txt)" docs/contrato/Emitir.java
java -cp "$consumer/target/classes;$(Get-Content target/consumer.txt)" docs/contrato/Ler.java
```

Compare as nove linhas com a tabela. O arquivo intermediário `target/events.tsv` preserva chave, valor do header e JSON antes da leitura. O separador de classpath no Linux é `:`.

## Decisões pendentes e tarefas condicionais

**Catálogo e Estoque**, com os mantenedores de ambos os serviços e dos clientes, devem decidir se letras são válidas e se zeros distinguem produtos. Até lá, preservar JSON, tópico e chave literal. Preferir texto se a identidade for lexical. Se o domínio for numérico, definir faixa e forma canônica com os clientes antes de restringir entradas.

1. **Consumer** deve inventariar chaves históricas, falhas e colisões com o catálogo. Para texto, ampliar persistência e índices, preencher a coluna textual a partir de fonte confiável e implantar leitura compatível com eventos antigos e novos antes de liberar novos SKUs. Zeros perdidos não podem ser inferidos do Long. Para números, tratar aliases históricos explicitamente. Isolar casos ambíguos para reconciliação antes do replay.
2. **Producer e clientes** devem manter a chave igual ao SKU enviado. Para números, migrar clientes antes de rejeitar formatos legados. Se houver troca de chave, pausar o SKU, drenar os registros antigos e reconciliar o saldo antes de retomar com uma única chave. Manter o particionamento estável.
3. **Ambos** devem testar em homologação producer antigo e novo com leitor compatível, eventos retidos e novos, ordem por chave e saldo após replay. Testar rollback do producer mantendo o leitor compatível. Bloquear retorno ao leitor antigo enquanto houver eventos incompatíveis.

## Reenvios após timeout

**Produto e Estoque** devem quantificar frequência, prejuízo de ajuste duplo, custo de reconciliação e prazo máximo de reenvio e replay com Operações. A idempotência Kafka não une POSTs independentes. Se o risco for aceitável, manter reconciliação e evitar retries cegos. Deduplicação adiciona escrita, índice único, retenção, limpeza e contenção por operação. Nenhum armazenamento foi adicionado.

Se for exigido efeito único, abrir tarefas coordenadas nesta ordem.

1. **Consumer** deve aceitar `operationId` opcional e manter o fluxo legado sem garantia para eventos sem ID. Em uma transação, reservar a chave única, gravar o hash do payload canônico (SKU literal, quantidade e operação) e aplicar o ajuste. Confirmar o offset após commit. Em concorrência, aguardar a transação vencedora. Com hash igual, ignorar a repetição. Com hash diferente, isolar o conflito e alertar sem novo ajuste. Em rollback, permitir nova tentativa.
2. **Producer** deve aceitar `Idempotency-Key` opcional (UUID global por ajuste neste endpoint, inclusive entre SKUs) e propagá-lo como `operationId`, omitindo o campo quando ausente. A resposta continua indicando publicação. Um conflito assíncrono não gera HTTP 409 imediato. Se isso for obrigatório, orçar também uma reserva persistente na entrada e publicação confiável.
3. **Clientes** devem gerar e persistir o UUID antes do primeiro POST e reutilizá-lo somente para a mesma intenção, inclusive após timeout. Nunca reciclar IDs. Reter registros por pelo menos o maior horizonte de retry, entrega tardia e replay, com margem operacional acordada. Fora da janela, reconciliar antes de reprocessar. Replay ilimitado exige histórico permanente ou reconstrução controlada.
4. **Ambos** devem validar coexistência com e sem ID antes de ativar clientes, incluindo original tardio após retry, concorrência, payload divergente, falha entre commit e offset, replay dentro e fora da janela e dois IDs para ajustes iguais. Exigir um efeito por ID válido dentro da janela. Em rollback, desativar a emissão primeiro e manter a deduplicação dos eventos em trânsito.
