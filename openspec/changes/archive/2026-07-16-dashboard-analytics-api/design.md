## Context

O domínio financeiro já isola dados por usuário e calcula extrato com `coalesce(dueDate, transactionDate)`. Não existe API de analytics: o dashboard web precisará de agregações anuais (barras, radar, Pareto) sem listar todas as transações. Esta change cobre apenas o contrato e a implementação no Spring Boot; a UI fica no front (`dashboard-monthly-consumption-charts`).

## Goals / Non-Goals

**Goals:**

- Endpoint autenticado único por ano com todos os blocos necessários ao dashboard.
- Regras de data/status consistentes com o extrato.
- Isolamento por usuário (tenant).
- OpenAPI atualizado.

**Non-Goals:**

- UI/gráficos no front ou no app mobile.
- Comparação multi-ano no mesmo response.
- Cache distribuído / materialização pré-agregada (MVP agrega sob demanda).
- Incluir `CANCELADA` nas somas.

## Decisions

### 1. Um endpoint composto

**Escolha:** `GET /api/analytics/dashboard?year={yyyy}` retorna:
- `year: int`
- `availableYears: int[]` (desc)
- `monthlyTotals: { month, expenseTotal, incomeTotal }[]` (sempre 12 entradas, zeros 0)
- `tagRadar: { yearTotals: { tag, amount }[], monthly: { month, tags: { tag, amount }[] }[] }`
- `expensePareto: { tag, amount, percent, cumulativePercent }[]` (despesas com tag, ordenado desc)

**Alternativa:** endpoints separados. Rejeitada para o caso de uso do dashboard (um round-trip).

### 2. Data efetiva e filtros

- Data: `coalesce(dueDate, transactionDate)`
- Excluir `status = CANCELADA`
- Escopo: `userId` da sessão
- Barras: todas as transações do ano (com ou sem tag)
- Radar/Pareto: apenas despesas **com** pelo menos uma tag; multi-tag atribui o valor integral a cada tag
- Pareto `%` sobre o total de despesas tagueadas do ano (não sobre o total geral de despesas)

### 3. Implementação da agregação

**Escolha MVP:** service carrega transações do usuário no intervalo do ano (e, se barato, query auxiliar de anos distintos) e agrega em memória. Se volume exigir depois, extrair JPQL GROUP BY.

**Auth:** mesmo padrão dos controllers de finance (`CurrentUser` / sessão).

### 4. Validação de `year`

**Escolha:** `year` obrigatório, inteiro razoável (ex. 2000–2100); inválido → `400`. Ano sem dados → `200` com zeros/`availableYears` preenchido.

## Risks / Trade-offs

- **[Carga em memória]** Usuário com muitas transações → Mitigação: filtrar por intervalo do ano no repositório; evoluir para SQL agregado se necessário.
- **[Multi-tag]** Soma por tag pode ultrapassar o total de despesas → Mitigação: documentar no OpenAPI; front explica no radar/Pareto.
- **[Ordem de deploy]** Front depende deste endpoint → Mitigação: entregar API antes ou em paralelo com mocks no front.

## Migration Plan

1. Deploy API (backward compatible).
2. Front passa a consumir o endpoint.
3. Rollback da API: front cai no erro de analytics; projeção permanece se implementada de forma independente.

## Open Questions

- Nenhuma bloqueante.
