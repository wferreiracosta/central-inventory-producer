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
* **Docker/Docker Compose** (Para rodar o Kafka e Zookeeper localmente)

## API

### Publicar Evento de Estoque

Endpoint responsável por receber e publicar um novo evento de operação de estoque.

* **URL:** `/api/inventory/adjust`
* **Método:** `POST`

* **Descrição:** Solicita ajuste de estoque (incremento, decremento ou criar).
  O request é convertido em evento e enviado para uma fila, garantindo
  processamento assíncrono e seguro.
  * increment (increment) -> Incrementar quantidade de produtos
  * decrementar (decrement) -> Decrementar quantidade de produtos
  * criar (create) -> Criar registro do produto no estoque

Payload

```json
{
 "sku": "12345",
 "quantity": 10,
 "operation": "increment" // "increment", "decrement" or "create"
}
```
Resposta Imediata (202 Accepted):

```json
{
 "sent": "true",
 "errorMessage": "",
 "timestamp": "2023-10-18 14:30:55"
}
```

## Ambiente de Desenvolvimento com Docker

Para facilitar a execução do ambiente de mensageria, o projeto inclui um arquivo `docker-compose.yaml` que sobe os seguintes serviços:

- **Kafka:** O broker de mensagens para a comunicação assíncrona.
- **Kafdrop:** Uma interface web para visualizar e gerenciar o estado do Kafka.

### Como Executar

1.  **Subir os contêineres:**
    Navegue até a raiz do projeto e execute o seguinte comando para iniciar os serviços em background:
    ```bash
    docker-compose up -d
    ```

2.  **Verificar os serviços:**
    - O **Kafka** estará disponível para a aplicação na porta `9092`.
    - Você pode acessar a interface do **Kafdrop** no seu navegador para monitorar os tópicos e mensagens:
      `http://localhost:19000`

3.  **Derrubar os contêineres:**
    Quando terminar de usar, execute o comando abaixo para parar e remover os contêineres:
    ```bash
    docker-compose down
    ```