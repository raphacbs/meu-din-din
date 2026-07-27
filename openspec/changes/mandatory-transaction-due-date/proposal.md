## Why

A data de vencimento é central para status (`A_VENCER`, `VENCE_HOJE`, `ATRASADA`) e para o extrato do Meu mês, mas hoje só `DESPESA` avulsa e recorrências exigem `dueDate` — `RECEITA` pode ser criada/atualizada sem vencimento. Isso gera inconsistência entre tipos e força fallbacks (`coalesce(dueDate, transactionDate)`) que atrapalham o modelo mental do produto.

## What Changes

- Exigir `dueDate` em create e update para **qualquer** transação avulsa (`DESPESA` e `RECEITA`), não só despesa.
- Manter a regra atual de recorrência: `dueDate` obrigatório quando há objeto `recurrence`.
- Manter parcelamento: vencimento das parcelas derivado de `installment.firstDueDate` (o `dueDate` do upsert pode continuar ausente nesse caminho).
- **BREAKING**: clientes que criavam/atualizavam `RECEITA` sem `dueDate` passam a receber erro de validação.
- Sem mudança de comportamento na exclusão de grupo parcelado (já remove todas as parcelas); o aviso e o uso do endpoint de grupo ficam no frontend.

## Capabilities

### New Capabilities

<!-- nenhuma — apenas endurecimento de regra existente -->

### Modified Capabilities

- `transactions-core`: tornar `dueDate` obrigatório para create/update de `RECEITA` (e documentar explicitamente a obrigatoriedade para ambos os tipos no fluxo avulso).

## Impact

- `TransactionService.validateRequest` e testes de integração de create/update.
- Possível reforço em `TransactionUpsertRequest` (`@NotNull` condicional ou documentação OpenAPI) — a regra de negócio continua no service quando o caminho parcelado isenta o campo.
- Extrato: com vencimento sempre presente em novas/atualizadas avulsas, o fallback para `transactionDate` fica relevante sobretudo para dados legados.
- Frontend companion: change `transactions-settings-meu-mes-polish` (repo `meu-din-din-front`).
