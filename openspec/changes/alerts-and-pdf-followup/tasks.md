## 1. Fundacao de eventos e persistencia

- [ ] 1.1 Criar migracoes Flyway para eventos de atraso, tentativas de notificacao e jobs de PDF.
- [ ] 1.2 Definir modelos de estado para processamento assíncrono com idempotencia.
- [ ] 1.3 Implementar repositories com escopo obrigatorio por usuario/tenant.

## 2. Deteccao de atraso

- [ ] 2.1 Implementar regras de elegibilidade de atraso por data de vencimento e status de pagamento.
- [ ] 2.2 Criar job periodico para gerar eventos de atraso sem duplicidade.
- [ ] 2.3 Cobrir deteccao com testes de fronteira temporal e isolamento entre usuarios.

## 3. Entrega de notificacoes

- [ ] 3.1 Implementar consumidor de eventos com roteamento para e-mail e push.
- [ ] 3.2 Integrar SMTP e Firebase Admin SDK com retries e backoff.
- [ ] 3.3 Registrar status final, motivo de falha e historico de tentativas por canal.

## 4. Geracao de PDF estilo fatura

- [ ] 4.1 Implementar endpoint para solicitacao assíncrona de relatorio por periodo.
- [ ] 4.2 Construir servico de geracao PDF com resumo financeiro e detalhamento de transacoes.
- [ ] 4.3 Implementar consulta de status e entrega de link temporario de download com controle de acesso.

## 5. Observabilidade e rollout

- [ ] 5.1 Adicionar metricas e logs estruturados para fila de notificacao e pipeline de PDF.
- [ ] 5.2 Habilitar rollout por feature flags para deteccao de atraso e envio multicanal.
- [ ] 5.3 Definir procedimentos de rollback operacional (pausar consumidores e desabilitar flags).
