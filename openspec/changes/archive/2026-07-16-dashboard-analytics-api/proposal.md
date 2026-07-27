## Why

O frontend do dashboard precisa de totais anuais/mensais e agregações por tag sem baixar todas as transações do usuário. Hoje a API só expõe listagem/extrato e projeção — não há endpoint de analytics, o que força agregação no cliente e duplica regras de data/status.

## What Changes

- Novo endpoint autenticado `GET /api/analytics/dashboard?year={yyyy}` com payload agregado para o dashboard:
  - totais mensais de despesas e receitas (12 meses);
  - somatórios por tag (ano + por mês) para radar;
  - série Pareto de despesas por tag (`amount`, `percent`, `cumulativePercent`);
  - lista de `availableYears` com dados do usuário.
- Regras de agregação alinhadas ao extrato: data efetiva `coalesce(dueDate, transactionDate)`; excluir `CANCELADA`; escopo apenas do usuário autenticado.
- Documentação OpenAPI/Postman do novo endpoint.
- Sem **BREAKING** em contratos existentes.
- UI do dashboard fica em change separada no front (`dashboard-monthly-consumption-charts`).

## Capabilities

### New Capabilities

- `dashboard-analytics`: endpoint e contrato de agregação anual/mensal para gráficos do dashboard (barras, radar de tags, Pareto).

### Modified Capabilities

- _(nenhuma)_

## Impact

- Novo controller/service/DTOs em `finance` (ex.: `AnalyticsController`, `AnalyticsService`).
- Possíveis queries no `TransactionRepository` (ou agregação em memória no service no MVP).
- Testes de integração/unidade do domínio financeiro.
- Consumidores: change de front `dashboard-monthly-consumption-charts` (repo `meu-din-din-front`).
