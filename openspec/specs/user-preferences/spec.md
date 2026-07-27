## Purpose

Preferências por usuário autenticado, persistidas para consumo pelos clientes (ex.: bloqueio de mutações em meses passados no frontend), sem enforcement server-side nesta fase.

## Requirements

### Requirement: Usuário lê e grava preferências
O sistema MUST permitir que o usuário autenticado leia e atualize suas preferências via `GET /api/users/me/preferences` e `PUT /api/users/me/preferences`. O payload MUST incluir o boolean `blockPastMonthMutations`. Quando o usuário ainda não possui preferências persistidas, o sistema MUST retornar `blockPastMonthMutations: true` como default.

#### Scenario: Leitura com default
- **WHEN** o usuário autenticado solicita `GET /api/users/me/preferences` e ainda não salvou preferências
- **THEN** o sistema responde com `blockPastMonthMutations` igual a `true`

#### Scenario: Atualização de preferência
- **WHEN** o usuário autenticado envia `PUT /api/users/me/preferences` com `blockPastMonthMutations` `false`
- **THEN** o sistema persiste o valor no escopo daquele usuário
- **AND** um `GET` subsequente retorna `blockPastMonthMutations` igual a `false`

#### Scenario: Isolamento por usuário
- **WHEN** um usuário tenta ler ou alterar preferências
- **THEN** o sistema aplica apenas as preferências do próprio usuário autenticado

### Requirement: Preferência não enforça mutações no servidor nesta fase
O sistema MUST persistir `blockPastMonthMutations` para consumo pelos clientes. O sistema MUST NOT rejeitar `PUT`/`DELETE` de transações de meses passados com base nessa preferência nesta fase (o gate permanece no frontend).

#### Scenario: Mutação de mês passado ainda permitida na API
- **WHEN** um usuário com `blockPastMonthMutations` `true` envia exclusão ou atualização de uma transação de mês passado
- **THEN** o sistema processa a mutação pelas regras normais de ownership e validação de domínio
- **AND** NÃO rejeita exclusivamente por causa da preferência
