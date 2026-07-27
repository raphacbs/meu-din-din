## Context

O domínio já materializa séries recorrentes e permite `DELETE` de uma transação, delete de grupo de parcelas e desativação de recorrência (sem apagar ocorrências). Preferências de usuário não existem. O frontend precisa de (1) persistência de `blockPastMonthMutations` e (2) exclusão “esta ocorrência e todas as futuras” na mesma série `RECORRENCIA`.

## Goals / Non-Goals

**Goals:**

- CRUD de preferências do usuário autenticado com o boolean de bloqueio de meses passados.
- Endpoint idempotente/seguro para apagar a ocorrência alvo e todas as posteriores do mesmo grupo de recorrência, sem regenerá-las.
- Reforçar na spec que `paymentDate` nulo no update desfaz liquidação.

**Non-Goals:**

- Enforcement server-side do gate de meses passados (regra de produto no frontend nesta fase).
- Exclusão em cascata para parcelamentos (já há delete do grupo).
- Preferências além do boolean acordado (extensível, mas não obrigatório agora).

## Decisions

### 1. Preferências em recurso dedicado

- **Decisão:** `GET /api/users/me/preferences` e `PUT /api/users/me/preferences` com body/JSON contendo `blockPastMonthMutations: boolean` (default `true` se ausente no banco).
- **Persistência:** coluna JSON ou colunas tipadas na entidade `User` (ou tabela `user_preferences` 1:1). Preferir colunas tipadas para o boolean inicial + margem para JSON opcional depois, **ou** uma coluna `preferences_json` com merge shallow no PUT.
- **Alternativa rejeitada:** cookie-only / só frontend — o produto pediu contrato de API.

### 2. Delete “esta e futuras”

- **Decisão:** `DELETE /api/transactions/{transactionId}/recurrence/from-here` (nome ilustrativo; path final no design de API).
- **Comportamento:**
  1. Validar ownership e que a transação pertence a grupo `RECORRENCIA`.
  2. Determinar a data de ocorrência de referência (`dueDate` ?? `transactionDate`).
  3. Remover a transação alvo e todas do mesmo `groupId` com data de ocorrência ≥ referência (incluindo anexos/tags).
  4. Ajustar a regra: `nextOccurrenceDate` / `generation_until_date` / ou inativar a série de forma que o job diário **não** rematerialize as datas removidas. Preferência: avançar `nextOccurrenceDate` para depois da última data removida e, se a série ficaria sem ocorrências futuras válidas antes do horizonte, marcar `INATIVA` ou truncar `generation_until_date` para o dia anterior à referência.
- **Alternativa rejeitada:** cliente deletar em loop (parcial, lento, inconsistente com materialização).

### 3. Desfazer pagamento

- **Decisão:** nenhum endpoint novo; `PUT` com `paymentDate` null já recalcula status. Spec ADDED/MODIFIED apenas torna o cenário explícito.

## Risks / Trade-offs

- [Job rematerializa o que foi apagado] → Mitigation: truncar horizonte / avançar nextOccurrence / inativar conforme decisão 2.
- [Apagar ocorrência paga no meio da série] → Mitigation: permitido; exclusão é explícita com confirmação no cliente.
- [Preferências sem auth] → Mitigation: sempre escopo do `CurrentUserProvider`.

## Migration Plan

1. Migration Flyway/Liquibase para preferências com default `true`.
2. Deploy endpoints; front continua em localStorage até plugar o client.
3. Deploy delete-from-here; front habilita a segunda opção do confirm.

## Open Questions

- Path exato do delete (`/recurrence/from-here` vs query `scope=FROM_HERE`) — escolher na implementação; a spec descreve o comportamento, não trava o path final além do contrato documentado no design/OpenAPI.
