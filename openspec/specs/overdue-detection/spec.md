# overdue-detection

## Purpose

Detecção de transações pendentes em atraso e geração de eventos de alerta por usuário.

## Requirements

### Requirement: Deteccao de pendencias em atraso
O sistema MUST identificar transacoes elegiveis para atraso com base na data de vencimento, status de pagamento e regras de janela temporal.

#### Scenario: Transacao torna-se atrasada
- **WHEN** uma transacao nao paga ultrapassa a janela de vencimento configurada
- **THEN** o sistema marca a transacao como elegivel para alerta de atraso

### Requirement: Geracao de eventos de alerta com escopo de usuario
O sistema MUST gerar eventos de alerta vinculados ao usuario dono da transacao em atraso.

#### Scenario: Criacao de evento de atraso
- **WHEN** o processo de deteccao encontra pendencia em atraso
- **THEN** o sistema cria evento com referencia ao usuario correto e sem dados de outros tenants
