## Why

Depois da consolidacao do nucleo financeiro, o proximo valor de produto e aumentar acompanhamento e comunicacao com o usuario. Alertas de atraso e relatorios PDF tornam o app mais acionavel e melhoram confianca sobre a situacao financeira.

## What Changes

- Introduzir deteccao de transacoes em atraso para acionar comunicacoes de cobranca e lembrete.
- Adicionar pipeline de envio de notificacoes por e-mail e push mobile (FCM/APNs), com politica de tentativas.
- Criar geracao de relatorios PDF no formato de fatura, com resumo e detalhamento por periodo.
- Definir execucao assíncrona para alertas e PDF, evitando impacto na latencia dos endpoints transacionais.
- Padronizar rastreabilidade de eventos de notificacao e geracao de documento.

## Capabilities

### New Capabilities
- `overdue-detection`: identificacao de pendencias e elegibilidade de alertas por regra temporal.
- `notification-delivery`: envio de alertas por e-mail e push com controle de retries e status.
- `billing-style-pdf-report`: geracao de relatorio PDF estilo fatura por periodo e usuario.

### Modified Capabilities
- Nenhuma.

## Impact

- Novos jobs/consumidores para processamento assíncrono.
- Integracoes com SMTP e Firebase Admin SDK (FCM/APNs).
- Novos endpoints para solicitacao e consulta de relatarios PDF.
- Persistencia de eventos de alerta, tentativas e status de entrega.
- Custos operacionais e observabilidade de fila/processamento.
