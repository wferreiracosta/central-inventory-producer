# 02B — Tornar o Kafka local reproduzível

**Prioridade:** alta. **Dependência:** 01. **Paralelo com:** 02A.

## Evidência

docker-compose.yaml usa imagens latest, configuração KRaft, listeners interno e externo, e depends_on simples para Kafdrop. application.properties contém bootstrap em localhost e uma configuração de grupo consumidor que não faz parte do fluxo de publicação.

## Trabalho

- Fixe versões verificadas de Kafka e Kafdrop. Confirme os requisitos KRaft da imagem escolhida, incluindo o identificador do cluster quando aplicável. Preserve acesso pelo host e pela rede do Compose. Remova o campo version obsoleto.
- Defina healthcheck que comprove readiness do broker. Faça o Kafdrop aguardar o broker e torne a criação do tópico local explícita e repetível. Preserve os padrões localhost:9092 e central-inventory-adjust, com configuração externa via propriedades Spring e variáveis de ambiente.
- Remova a configuração de grupo consumidor se a suíte comprovar que ninguém a usa neste serviço. Documente comandos do ambiente local e, se houver volume, como ele afeta a repetição dos testes. Mantenha mudanças no README restritas à seção de Docker/configuração.

## Aceite

- docker compose config --quiet passa. Em um ambiente local com Docker, o broker fica saudável, o tópico existe, o Kafdrop conecta e um POST válido produz uma mensagem consumível pelo host.
- O smoke test funciona sem depender de um tópico criado manualmente. A suíte com broker embarcado continua independente do Compose.
