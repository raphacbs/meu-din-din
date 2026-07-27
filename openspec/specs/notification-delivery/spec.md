# notification-delivery

## Purpose

Entrega multicanal de alertas de atraso com retries, rastreamento de estado e idempotência.

## Requirements

### Requirement: Entrega multicanal de alertas
O sistema MUST enviar alertas de atraso por e-mail e push quando os canais estiverem habilitados para o usuario.

#### Scenario: Envio para canais habilitados
- **WHEN** um evento de atraso e processado para usuario com e-mail e push ativos
- **THEN** o sistema dispara notificacao nos dois canais suportados

### Requirement: Retries e estado de entrega
O sistema MUST registrar tentativas, resultado final e motivo de falha para cada envio.

#### Scenario: Falha temporaria no provedor
- **WHEN** um envio falha por indisponibilidade temporaria do provedor externo
- **THEN** o sistema agenda nova tentativa com backoff e preserva historico da tentativa anterior

### Requirement: Idempotencia de notificacao
O sistema MUST impedir duplicidade de envio para o mesmo evento e canal dentro da mesma janela de processamento.

#### Scenario: Reprocessamento de evento ja enviado
- **WHEN** o mesmo evento de alerta e reprocessado apos sucesso anterior no canal
- **THEN** o sistema ignora envio duplicado e mantem o estado original de sucesso
