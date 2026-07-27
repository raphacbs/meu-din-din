## Context

Hoje quitação é `PUT /api/transactions/{id}` com `paymentDate`; exclusão é `DELETE` unitário, `DELETE .../recurrence/from-here` ou `DELETE .../groups/{groupId}/installments`. O único batch existente é criação na importação de fatura (`POST /api/transactions/import/batch`) com relatório best-effort. O frontend Meu mês (change `meu-mes-batch-settle-delete`) precisa liquidar e excluir N itens em uma requisição.

## Goals / Non-Goals

**Goals:**

- Endpoints autenticados de settle e delete em lote, reutilizando a lógica de domínio unitária.
- Resposta best-effort com sucessos e falhas por item.
- Isolamento por usuário e mesmas regras de status/escopo já existentes.
- Documentação OpenAPI.

**Non-Goals:**

- Alterar semântica dos endpoints unitários.
- Batch de create/update genérico além de settle/delete.
- UI (responsabilidade do frontend).
- Transação DB all-or-nothing no lote inteiro (best-effort por item, como no import).

## Decisions

### 1. Endpoints dedicados (não query multi-id em DELETE)

- `POST /api/transactions/batch/settle`
- `POST /api/transactions/batch/delete`
- **Alternativa:** `DELETE` com body de ids — menos idiomático e ruim para escopos heterogêneos.
- **Rationale:** POST com body tipado; alinhado ao batch de import; CSRF/auth iguais às demais mutations.

### 2. Contrato de settle

```json
{
  "ids": ["uuid", "..."],
  "paymentDate": "2026-07-17" | null
}
```

- `paymentDate` presente (data) → liquida todas as ids válidas com essa data (status recalculado).
- `paymentDate` `null` → desfaz liquidação (limpa `paymentDate`, recalcula status) — suportado na API mesmo se o front v1 não usar.
- Ausência do campo vs null: seguir convenção Jackson/API existente; preferir campo explícito nullable.
- Item já liquidado com mesma intenção (já tem paymentDate e request quer setar data): tratar como sucesso no-op ou falha de negócio leve — **preferência: sucesso idempotente** se já pago e request traz data; falha se cancelada ou fora do escopo.
- Só processar transações do `userId` autenticado; ids inexistentes/outros usuários → failure no relatório, sem vazar existência de outros tenants além do padrão atual de 404 unitário (no batch, failure por id sem detalhes de outro user).

### 3. Contrato de delete

```json
{
  "items": [
    { "id": "uuid", "scope": "SINGLE" | "RECURRENCE_FROM_HERE" | "INSTALLMENT_GROUP" }
  ]
}
```

- `SINGLE` → mesmo que `DELETE /{id}`
- `RECURRENCE_FROM_HERE` → mesmo que from-here
- `INSTALLMENT_GROUP` → resolve o `groupId` da transação e apaga o grupo parcelado (mesmo que delete de installments); se a transação não for `PARCELAMENTO`, failure naquele item
- Deduplicar grupos: se duas parcelas do mesmo grupo vierem com `INSTALLMENT_GROUP`, processar o grupo uma vez e marcar ambos como succeeded (ou o segundo como succeeded/no-op)

### 4. Resposta best-effort

```json
{
  "succeeded": ["uuid", "..."],
  "failures": [
    { "id": "uuid", "message": "..." }
  ]
}
```

- HTTP 200 se o request é válido (mesmo com failures parciais); 400 se o lote está vazio ou payload inválido; 401/403 se não autenticado.
- Alternativa all-or-nothing rejeitada: pior UX quando 1 de 20 falha.

### 5. Implementação no service

- Loop (ou batch load + loop) chamando métodos privados/existentes de update paymentDate / delete / from-here / deleteInstallmentGroup.
- Carregar entidades do usuário em uma query `WHERE id IN (...) AND userId = ?` para settle; para delete, processar item a item com as mesmas guards.
- Limite máximo de itens por request (ex.: 100) com validação 400 se exceder.
- Sem nova tabela; sem migration de schema.

### 6. Segurança

- Mesmos filtros de autenticação/CSRF das mutations de `TransactionController`.
- Nunca mutar registro fora do escopo do usuário.

## Risks / Trade-offs

- **[Risco]** Loop N deletes lentos → Mitigation: limite 100; carga em batch; aceitável para Meu mês.
- **[Risco]** Duplicata de grupo no delete → Mitigation: dedupe por `groupId` no processamento.
- **[Risco]** Divergência front/back no escopo padrão → Mitigation: contratos espelhados nas duas changes; front documenta default `SINGLE` / `INSTALLMENT_GROUP`.
- **[Trade-off]** Best-effort vs transação única → consistência parcial possível; espelha import batch e é o desejado para UX.

## Migration Plan

1. Ship endpoints + OpenAPI + testes.
2. Frontend passa a consumir.
3. Rollback: remover endpoints ou feature-flag no front; unitários intactos.

## Open Questions

- Nome exato do path (`/batch/settle` vs `/batch/pay`) — **settle** escolhido por cobrir pay e unpay.
- Limite 100 é suficiente? Ajustável por config se necessário depois.
