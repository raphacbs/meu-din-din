## 1. Contrato e DTOs

- [x] 1.1 Criar records/DTOs de resposta (`DashboardAnalyticsResponse`, monthly totals, tag radar, expense Pareto)
- [x] 1.2 Validar query param `year` (obrigatório, inteiro em faixa razoável)

## 2. Agregação e endpoint

- [x] 2.1 Implementar service: excluir `CANCELADA`, data efetiva `coalesce(dueDate, transactionDate)`, escopo por usuário; montar `monthlyTotals`, `tagRadar`, `expensePareto`, `availableYears`
- [x] 2.2 Expor `GET /api/analytics/dashboard?year={yyyy}` autenticado no mesmo padrão dos controllers de finance
- [x] 2.3 Documentar endpoint no OpenAPI/Postman

## 3. Testes

- [x] 3.1 Testes de service/controller: ano com dados, ano vazio (zeros + `availableYears`), exclusão de canceladas, isolamento por usuário, multi-tag, `year` inválido
- [x] 3.2 Rodar suíte relevante do módulo finance
