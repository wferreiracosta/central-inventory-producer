# 01 — Fixar a base de build e tornar o teste Kafka determinístico

**Prioridade:** alta. **Dependências:** nenhuma.

## Evidência

O POM usa Spring Boot 3.1.5 com Springdoc 2.5.0. O teste com Embedded Kafka usa bootstrap padrão da aplicação e não declara explicitamente o vínculo com o broker embarcado. Os casos parametrizados reutilizam o grupo testGroup e o mesmo SKU, e verificam o JSON sem conferir a chave da mensagem. Não há workflow de CI no checkout analisado.

## Trabalho

- Execute o wrapper com Java 17 e registre a linha de base. Confira a compatibilidade Boot/Springdoc com a matriz oficial e ajuste o POM se necessário. Mantenha a atualização de dependências focada e valide também /v3/api-docs.
- Vincule explicitamente spring.kafka.bootstrap-servers ao Embedded Kafka. Isole as leituras dos casos de publicação por posição inicial ou por identificador exclusivo com filtragem dentro de um prazo fixo. Confira a chave, o payload e as três operações.
- Adicione CI com Java 17 e Maven Wrapper para executar verify em pushes e pull requests. O Kafka embarcado deve bastar para a suíte.

## Aceite

- A suíte passa duas vezes seguidas sem Compose e sem depender de localhost:9092.
- GET /v3/api-docs retorna a operação POST. O teste Kafka comprova tópico, chave e JSON para todas as operações.
- Entregue o log resumido do wrapper e identifique a combinação Boot/Springdoc validada. Se a CI ainda não tiver rodado, reporte a verificação local separadamente.
