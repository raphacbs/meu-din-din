## 1. Validação de dueDate

- [ ] 1.1 Atualizar `TransactionService.validateRequest` para exigir `dueDate` em create/update avulso de `DESPESA` e `RECEITA` (manter isenção quando `installment != null` na criação)
- [ ] 1.2 Garantir que recorrência continue exigindo `dueDate` e que parcelamento continue usando `firstDueDate`

## 2. Testes

- [ ] 2.1 Adicionar/ajustar teste de integração: criar `RECEITA` avulsa sem `dueDate` → 400
- [ ] 2.2 Adicionar/ajustar teste de integração: criar `RECEITA` avulsa com `dueDate` → sucesso
- [ ] 2.3 Confirmar que criação parcelada sem `dueDate` raiz e com `firstDueDate` continua passando
- [ ] 2.4 Confirmar que update avulso sem `dueDate` é rejeitado para ambos os tipos
