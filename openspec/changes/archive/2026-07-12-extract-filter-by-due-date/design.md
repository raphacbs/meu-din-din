## Context

O extrato (`TransactionService.extract` → `TransactionRepository.findExtractForUser`) filtra e ordena por `transactionDate`. Os clientes enviam o intervalo via headers `X-From-Date` / `X-To-Date` (default: últimos 30 dias até hoje). O mesmo método alimenta `GET /api/transactions/extract` e a tela SDUI de extrato.

Na prática, o período relevante para o usuário é o vencimento (`dueDate`). Despesas e recorrências já exigem `dueDate`; receitas podem omiti-lo.

## Goals / Non-Goals

**Goals:**

- Filtrar e ordenar o extrato pela data de vencimento.
- Preservar o contrato de headers e defaults do intervalo.
- Não excluir transações sem `dueDate` do extrato.

**Non-Goals:**

- Alterar listagem geral (`GET /api/transactions`), projeção de saldo ou cálculo de status.
- Migrar dados existentes ou tornar `dueDate` obrigatório para `RECEITA`.
- Mudar o payload de resposta (continua expondo `transactionDate` e `dueDate`).

## Decisions

### 1. Data efetiva = `COALESCE(dueDate, transactionDate)`

- **Escolha:** na query do extrato, a data de referência do filtro e da ordenação é `coalesce(t.dueDate, t.transactionDate)`.
- **Por quê:** atende o pedido de filtrar por vencimento sem ocultar receitas (ou outros lançamentos) sem `dueDate`.
- **Alternativa rejeitada:** filtrar só por `dueDate` — descartaria registros com vencimento nulo.
- **Alternativa rejeitada:** exigir `dueDate` em todos os tipos — fora do escopo e quebraria validações atuais de `RECEITA`.

### 2. Manter defaults e superfície da API

- **Escolha:** defaults `from = today - 30d`, `to = today`; headers inalterados; apenas a semântica do intervalo muda (**BREAKING** para quem assumia `transactionDate`).
- **Por quê:** mudança mínima e previsível para clientes.

### 3. Um único ponto de mudança na query

- **Escolha:** ajustar só `findExtractForUser` (e testes/docs). `TransactionService.extract` permanece orquestrando defaults.
- **Por quê:** o SDUI e o REST já compartilham o service; não há duplicação de regra de filtro.

## Risks / Trade-offs

- [Clientes que montavam o período pela data da transação veem conjuntos diferentes] → Comunicar **BREAKING** na change; alinhar front/app ao vencimento.
- [JPQL `coalesce` / índice] → Aceitável no volume atual; se houver índice só em `transactionDate`, considerar índice em `dueDate` depois se a query pesar.
- [Transação com `dueDate` no período e `transactionDate` fora] → Agora entra no extrato (comportamento desejado).

## Migration Plan

1. Alterar a query e os testes.
2. Atualizar documentação da skill/endpoints se citar o critério do extrato.
3. Deploy backend; front/app passam a tratar o intervalo como vencimento (sem mudança de headers).
4. Rollback: reverter a query para `transactionDate`.

## Open Questions

- Nenhuma bloqueante. Se no futuro `RECEITA` passar a exigir `dueDate`, o `coalesce` pode ser simplificado para `dueDate` puro.
