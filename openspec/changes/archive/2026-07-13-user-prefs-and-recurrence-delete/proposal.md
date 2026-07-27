## Why

O frontend de Meu mês precisa desfazer quitação (já coberto por `paymentDate` nullable), excluir ocorrências recorrentes a partir de uma data, e persistir preferências de usuário (bloqueio de edição/exclusão de meses passados). Hoje não há endpoint de preferências nem exclusão em cascata “esta e futuras” na série recorrente.

## What Changes

- Adicionar API de preferências do usuário autenticado (`GET`/`PUT`) incluindo o boolean `blockPastMonthMutations` (label de produto: “Bloquear edição e exclusão de meses passados”).
- Adicionar exclusão de ocorrência recorrente **e todas as futuras** do mesmo grupo a partir da transação escolhida, ajustando a regra de materialização para não regenerar o que foi removido.
- Documentar explicitamente que limpar `paymentDate` via `PUT` recalcula o status (desfazer quitação/recebimento) — comportamento já implícito no CRUD, reforçado na spec.

## Capabilities

### New Capabilities

- `user-preferences`: leitura e gravação de preferências do usuário autenticado.

### Modified Capabilities

- `transactions-core`: exclusão de ocorrência recorrente com escopo “esta e futuras”; reforço do desfazer pagamento via `paymentDate` nulo.

## Impact

- Novos endpoints sob `/api/users/me/preferences` (ou equivalente).
- Novo endpoint ou extensão de delete em `/api/transactions` / grupos de recorrência.
- Persistência de preferências (tabela/coluna no usuário ou store de settings).
- Ajuste em `RecurrenceMaterializationService` / `nextOccurrenceDate` / `generation_until_date` ao apagar futuras.
- Testes de integração de domínio e contrato Postman/OpenAPI quando aplicável.
- Consumidores: frontend `meu-mes-crud-hub` (localStorage primeiro; sync depois).
