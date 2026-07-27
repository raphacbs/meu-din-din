## Context

Com o nucleo financeiro entregue na change anterior, esta fase adiciona comunicacao proativa (alertas) e capacidade de comprovacao/consulta offline (PDF estilo fatura). O escopo exige integracoes externas (SMTP e Firebase), processamento assíncrono e rastreabilidade de entrega.

Restrições:
- evitar impacto de latencia nos endpoints transacionais;
- garantir isolamento por usuario na emissao de alertas e documentos;
- suportar volume variavel sem perda de eventos.

## Goals / Non-Goals

**Goals:**
- Detectar itens em atraso com regras temporais configuraveis.
- Enviar alertas por e-mail e push com retries e status de entrega.
- Gerar PDF no formato de fatura por periodo, com acesso seguro por usuario.
- Estruturar pipeline assíncrono com observabilidade basica de falhas.

**Non-Goals:**
- Reprojetar o dominio de transacoes da change anterior.
- Implementar motor de template altamente customizavel por tenant nesta fase.
- Cobrir canais adicionais fora de e-mail e push.

## Decisions

1. **Arquitetura assíncrona com outbox/fila**
   - Decisao: eventos de atraso e solicitacoes de PDF entram em fila para processamento por workers.
   - Racional: desacopla UX da latencia de integracoes externas.
   - Alternativa considerada: envio/geracao síncrona no request HTTP; rejeitada por risco de timeout e baixa resiliencia.

2. **Modelo de entrega com tentativas e idempotencia**
   - Decisao: cada mensagem tera chave idempotente, contador de tentativas e estado final.
   - Racional: evita duplicidade e melhora rastreabilidade operacional.
   - Alternativa considerada: tentativas sem persistencia de estado; rejeitada por dificultar auditoria e suporte.

3. **PDF gerado por demanda com armazenamento temporario**
   - Decisao: gerar documento quando solicitado, persistir metadados e disponibilizar link temporario de download.
   - Racional: reduz custo de pre-geracao e facilita controle de acesso.
   - Alternativa considerada: pre-geracao diaria para todos os usuarios; rejeitada por custo e desperdicio.

4. **Separacao de capacidades por dominio**
   - Decisao: separar deteccao de atraso, entrega de notificacao e geracao de PDF em capacidades distintas.
   - Racional: facilita evolucao independente, testes e priorizacao.
   - Alternativa considerada: fluxo unico monolitico; rejeitada por alto acoplamento.

## Risks / Trade-offs

- **[Atraso de fila em picos]** Entregas podem sair depois da janela ideal -> **Mitigacao**: monitorar backlog, escalar workers e aplicar prioridade por severidade.
- **[Falhas em provedores externos]** SMTP/FCM podem indisponibilizar -> **Mitigacao**: retries com backoff e estado final de falha acionavel.
- **[Custos de geracao PDF]** Picos de geracao podem elevar custo computacional -> **Mitigacao**: limitar concorrencia, caching curto e expiracao de artefatos.
- **[Risco de vazamento cross-tenant]** Evento mal escopado pode notificar usuario errado -> **Mitigacao**: validar ownership em toda etapa e auditar evento antes do envio.

## Migration Plan

1. Criar tabelas/migracoes para eventos de alerta, tentativas e jobs de PDF.
2. Publicar workers em modo observacao com baixo throughput inicial.
3. Habilitar deteccao de atraso por feature flag para pequena coorte.
4. Expandir envio de notificacoes por ondas ate cobertura total.
5. Habilitar endpoint de solicitacao/consulta de PDF e monitorar erro/latencia.
6. Definir rollback por desativacao de flags e pausa de consumidores.

## Open Questions

- Qual janela exata define "atraso" por tipo de transacao (global ou por categoria)?
- PDF precisa de multi-idioma nesta fase ou apenas formato unico inicial?
- Qual politica de retencao para historico de entrega e documentos gerados?
