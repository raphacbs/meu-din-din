## 1. Query do extrato

- [x] 1.1 Alterar `TransactionRepository.findExtractForUser` para filtrar e ordenar por `coalesce(t.dueDate, t.transactionDate)` no intervalo `fromDate`/`toDate`
- [x] 1.2 Confirmar que `TransactionService.extract` mantém defaults (últimos 30 dias → hoje) sem mudar a assinatura

## 2. Testes

- [x] 2.1 Adicionar teste de integração cobrindo inclusão por `dueDate` no intervalo com `transactionDate` fora
- [x] 2.2 Adicionar teste cobrindo exclusão quando `dueDate` está fora e `transactionDate` está dentro
- [x] 2.3 Adicionar teste cobrindo fallback: `dueDate` nulo e `transactionDate` no intervalo
- [x] 2.4 Rodar a suíte de testes financeira/extrato e corrigir regressões

## 3. Documentação

- [x] 3.1 Atualizar a descrição do extrato em `.cursor/skills/meu-din-din-api-react/endpoints.md` (e skill se necessário) para indicar filtro por vencimento
