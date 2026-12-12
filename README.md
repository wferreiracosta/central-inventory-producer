# Central Inventory Producer

Este projeto é um microsserviço que atua como o **Producer** (Produtor) na arquitetura de gestão de estoque distribuído.

Sua principal responsabilidade é atuar como o "portão de entrada" (gateway) para eventos de estoque. Ele recebe operações de inventário (como vendas, devoluções ou recebimentos) via uma API REST, valida essas operações e, em seguida, as publica de forma assíncrona em um tópico Kafka.

Este serviço desacopla os sistemas das lojas da infraestrutura de mensageria (Kafka). Dessa forma, o backend da loja só precisa fazer uma chamada HTTP simples, sem precisar conhecer os detalhes do Kafka.

## Arquitetura Proposta

* **Arquitetura Hexagonal:** Aplicamos o padrão Hexagonal (Ports & Adapters) para separar claramente a lógica de negócios das dependências externas (como Spring Boot, banco de dados e REST API). Isso permite fácil manutenção, testes unitários isolados e flexibilidade para mudar adaptadores sem impactar o core da aplicação.
* **Comunicação Assíncrona:** Operações críticas de incremento ou decremento de estoque são processadas via filas/eventos, garantindo alta disponibilidade e resiliência.

## Fluxo da Arquitetura

Este serviço é o ponto central de entrada para todos os eventos de estoque:

### Operação de venda
1.  O **Backend da Loja** realiza uma venda e salva no seu banco de dados local (garantindo a disponibilidade).
2.  O **Backend da Loja** faz uma chamada HTTP `POST` para este serviço (`CentralInventoryProducer`) com a operação `decrement`.
3.  O **CentralInventoryProducer** recebe a requisição, valida o payload (JSON).
4.  O serviço publica a mensagem serializada no tópico Kafka.
5.  O serviço `CentralInventoryConsumer` (em outro projeto) consome esta mensagem para atualizar o banco de dados central.

### Operação de adicionar produto no estoque
1.  O **Backend da Loja** adiciona mais quantidade do produto no seu banco de dados local.
2.  O **Backend da Loja** faz uma chamada HTTP `POST` para este serviço (`CentralInventoryProducer`) com a operação `increment`.
3.  O **CentralInventoryProducer** recebe a requisição, valida o payload (JSON).
4.  O serviço publica a mensagem serializada no tópico Kafka.
5.  O serviço `CentralInventoryConsumer` (em outro projeto) consome esta mensagem para atualizar o banco de dados central.

### Operação de criar produto no estoque
1.  O **Backend da Loja** cria o produto no seu banco de dados local.
2.  O **Backend da Loja** faz uma chamada HTTP `POST` para este serviço (`CentralInventoryProducer`) com a operação `create`.
3.  O **CentralInventoryProducer** recebe a requisição, valida o payload (JSON).
4.  O serviço publica a mensagem serializada no tópico Kafka.
5.  O serviço `CentralInventoryConsumer` (em outro projeto) consome esta mensagem para atualizar o banco de dados central.

## Tecnologias Utilizadas

* **Java 17+**
* **Spring Boot 3**
* **Spring Web** (Para expor a API REST)
* **Spring for Apache Kafka** (Para a produção de mensagens)
* **Maven** (Gerenciador de dependências)
* **Lombok** (Para reduzir boilerplate)
* **Docker/Docker Compose** (Para rodar o Kafka em modo KRaft localmente)

## API

### Publicar Evento de Estoque

Endpoint responsável por receber e publicar um novo evento de operação de estoque.

* **URL:** `/api/inventory/adjust`
* **Método:** `POST`

* **Descrição:** Solicita ajuste de estoque (incremento, decremento ou criar).
  A API aguarda a confirmação do Kafka antes de responder com sucesso.
  * increment (increment) -> Incrementar quantidade de produtos
  * decrementar (decrement) -> Decrementar quantidade de produtos
  * criar (create) -> Criar registro do produto no estoque

O SKU deve conter ao menos um caractere não branco. A quantidade é um inteiro não negativo.
Zero continua válido para as três operações enquanto a regra de negócio é revisada.

```json
{
  "sku": "12345",
  "quantity": 10,
  "operation": "increment"
}
```

O HTTP `202 Accepted` confirma que o Kafka reconheceu o evento. O consumer
aplica o ajuste de estoque separadamente.

```json
{
  "sent": true,
  "errorMessage": null,
  "timestamp": "2026-01-01T12:00:00.000+00:00"
}
```

| HTTP | Resultado |
| --- | --- |
| `400` | Corpo inválido. A resposta inclui `status`, `message`, `timestamp` e `errors`. |
| `503` | Falha transitória de publicação detectada pelo produtor. |
| `504` | Prazo do Kafka ou da requisição assíncrona expirado. |
| `500` | Falha inesperada de publicação. |

As falhas de publicação retornam `sent: false`, `errorMessage` e `timestamp`.
Em caso de timeout, o resultado do envio pode ser indeterminado: o Kafka pode
publicar o evento depois de a resposta HTTP ser enviada. Repetir o POST nessa
situação pode gerar um novo evento.

### Exemplos de erro

HTTP `400`

```json
{
  "status": 400,
  "message": "Request errors",
  "timestamp": "2026-01-01T12:00:00.000+00:00",
  "errors": [
    {
      "fieldName": "sku",
      "message": "SKU is required."
    }
  ]
}
```

HTTP `503`

```json
{
  "sent": false,
  "errorMessage": "Publication temporarily unavailable.",
  "timestamp": "2026-01-01T12:00:00.000+00:00"
}
```

HTTP `504`

```json
{
  "sent": false,
  "errorMessage": "Publication timed out.",
  "timestamp": "2026-01-01T12:00:00.000+00:00"
}
```

O contrato está em [OpenAPI](http://localhost:8080/v3/api-docs) e pode ser
testado no [Swagger UI](http://localhost:8080/swagger-ui/index.html).

## Ambiente de desenvolvimento com Docker

Na raiz do projeto, com Java 17 e Docker Compose, execute no PowerShell
ou substitua `.\mvnw.cmd` por `./mvnw` no Bash.

```sh
.\mvnw.cmd clean test
.\mvnw.cmd verify
docker compose up -d
.\mvnw.cmd spring-boot:run
```

O serviço `kafka-init` aguarda o broker saudável e cria o tópico padrão.
Em outro terminal, envie o ajuste e confira o HTTP 202 com `sent: true`.

```powershell
Invoke-WebRequest -UseBasicParsing -Method Post -Uri http://localhost:8080/api/inventory/adjust -ContentType application/json -Body '{"sku":"12345","quantity":10,"operation":"increment"}'
```

```bash
curl -i -H 'Content-Type: application/json' -d '{"sku":"12345","quantity":10,"operation":"increment"}' http://localhost:8080/api/inventory/adjust
```

No [Kafdrop](http://localhost:19000), abra `central-inventory-adjust` e
confira a mensagem mais recente com chave `12345`, quantidade 10 e operação
`increment`. Também é possível ler as chaves e eventos pelo terminal
(encerre com Ctrl+C).

```sh
docker compose exec kafka kafka-console-consumer --bootstrap-server kafka:29092 --topic central-inventory-adjust --from-beginning --property print.key=true
```

Um cliente Kafka no host também pode consumir pelo endereço
`localhost:9092`. Na rede Docker, o broker atende em `kafka:29092`.

Use `SPRING_KAFKA_BOOTSTRAP_SERVERS` para configurar o endereço na aplicação.
Se mudar o tópico com `APP_KAFKA_TOPIC_ADJUST`, defina o mesmo valor no Compose
e no processo da aplicação. O Compose usa armazenamento padrão do contêiner,
sem volume nomeado. `docker compose down` encerra o ambiente. Enquanto o mesmo
broker estiver em execução, o tópico mantém as mensagens anteriores.

### Prazos de publicação

O produtor pode bloquear até 3 s em `send` aguardando metadados ou espaço no
buffer (`max.block.ms`). Depois que o envio é enfileirado, o Kafka tem até 10 s
para confirmar ou falhar (`delivery.timeout.ms`), incluindo as tentativas
internas e o prazo de 5 s por pedido (`request.timeout.ms`). O Spring MVC
aguarda até 15 s no fluxo assíncrono, que começa após o retorno do controller.
O produtor usa `acks=all` e idempotência no Kafka para as tentativas internas
do mesmo envio.

### Métricas e diagnóstico

Filtre a saída da aplicação por `inventory.publication`. Cada linha registra
uma tentativa concluída, incluindo falhas antes do retorno de `send`.
`count` e `totalDurationNs` acumulam quantidade e tempo por resultado desde
o início da instância. `durationNs` mede o último envio em nanossegundos,
desde antes de `send` até a conclusão observada. Divida o total pela
contagem para obter a média. Retentativas internas e erros HTTP 400 não
geram novas contagens.

O resultado é do produtor Kafka. Se o MVC devolver 504 e a confirmação
chegar depois, o envio conta uma vez como `SUCCESS` (INFO). Falhas
`UNAVAILABLE` e `TIMEOUT` aparecem em WARN e `INTERNAL` em ERROR, com a
causa e o `correlationId` quando presente no MDC. Não há endpoint de métricas.

Para reproduzir sucesso e falhas simuladas sem parar o broker, execute
`.\mvnw.cmd -Dtest=InventoryPublicationMvcTest test` e procure
`inventory.publication` e `NetworkException` na saída.
