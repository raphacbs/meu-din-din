## Context

Hoje `TransactionService.validateRequest` exige `dueDate` para `DESPESA` avulsa e para qualquer payload com `recurrence`, mas permite `RECEITA` sem vencimento. O DTO `TransactionUpsertRequest` não anota `@NotNull` em `dueDate` porque o caminho de parcelamento usa `InstallmentRequest.firstDueDate` e deixa o `dueDate` do upsert nulo. A coluna `due_date` no banco permanece nullable por causa de dados legados e do fallback do extrato.

## Goals / Non-Goals

**Goals:**

- Rejeitar create/update avulso sem `dueDate` para `DESPESA` e `RECEITA`.
- Manter recorrência exigindo `dueDate` e parcelamento exigindo `firstDueDate`.
- Cobrir a regra com testes de integração.

**Non-Goals:**

- Migration `NOT NULL` em `due_date` (dados legados podem continuar nulos).
- Alterar exclusão de parcelamento (já remove o grupo inteiro via endpoint dedicado).
- Gate de preferências no backend.

## Decisions

1. **Regra no service, não `@NotNull` no DTO**  
   - Manter isenção quando `installment != null` na criação.  
   - Alternativa rejeitada: `@NotNull` global quebraria o contrato de parcelamento.

2. **Unificar mensagem de validação**  
   - Ex.: `"dueDate is required"` para avulsas de qualquer tipo e manter mensagem específica de recorrência se já existir.  
   - Alternativa: mensagens por tipo — pouco valor.

3. **Update de parcela individual**  
   - Continua exigindo `dueDate` no payload de update (parcelas já nascem com vencimento).  
   - Não reintroduzir objeto `installment` no update.

4. **Sem backfill obrigatório**  
   - Extrato segue com fallback `transactionDate` para nulos legados.

## Risks / Trade-offs

- [Clientes/API enviando RECEITA sem dueDate] → Mitigação: **BREAKING** documentado; frontend companion alinha validação.
- [Dados legados sem due_date] → Mitigação: coluna nullable + fallback do extrato; novos writes passam a preencher.

## Migration Plan

1. Ajustar `validateRequest` + testes.
2. Deploy API.
3. Frontend aplica validação obrigatória (change irmã).

Rollback: reverter a condição de `RECEITA` no service.

## Open Questions

- Nenhum bloqueante; backfill opcional de `due_date` pode ser change futura se o extrato legar demais no fallback.
