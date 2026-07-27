## Why

Hoje uma transacao recorrente cria apenas a transacao inicial e uma regra de recorrencia usada para projecao, mas nao materializa as proximas transacoes na base. Isso torna a recorrencia invisivel no extrato futuro e exige que o dominio diferencie claramente entre configuracao da serie e ocorrencias financeiras reais.

## What Changes

- Materializar transacoes recorrentes futuras no momento da criacao da serie, vinculando todas ao mesmo grupo recorrente.
- Adicionar `endDate` opcional ao contrato de recorrencia; quando informado, ele e inclusivo.
- Exigir `dueDate` para qualquer transacao recorrente, incluindo `RECEITA`, porque o vencimento passa a ser a ancora da serie.
- Quando `endDate` for nulo, gerar ocorrencias ate `dueDate.plusYears(1)`.
- Adicionar processamento diario para completar series recorrentes ativas quando houver ocorrencias faltantes dentro do horizonte permitido.
- Garantir que series `INATIVA` nao gerem novas transacoes e que transacoes ja materializadas sejam preservadas.

## Capabilities

### New Capabilities

- None.

### Modified Capabilities

- `transactions-core`: recorrencias deixam de ser apenas regras/projecoes e passam a materializar ocorrencias futuras com fim opcional, horizonte padrao e processamento diario.

## Impact

- API de criacao/atualizacao de transacoes: payload `recurrence` passa a aceitar `endDate` e recorrencia passa a exigir `dueDate`.
- Persistencia: `recurrence_rule` precisa armazenar fim informado e/ou horizonte de geracao para series sem fim explicito.
- Servicos de transacao: criacao recorrente passa a gerar multiplas transacoes.
- Jobs agendados: novo processamento diario para gerar ocorrencias faltantes de series ativas.
- Testes de dominio/transacao: cobrir materializacao inicial, fim inclusivo, horizonte padrao por `dueDate`, idempotencia do job e bloqueio de geracao para series inativas.
