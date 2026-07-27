## 1. Contratos HTTP

- [x] 1.1 Criar DTO de request `InstallmentGroupUpdateRequest` (`installmentCount`, `installmentAmount`, `firstDueDate`, `description`, `tags`)
- [x] 1.2 Expor `GET /api/transactions/groups/{groupId}/installments` retornando `EnvelopeResponse<List<TransactionResponse>>`
- [x] 1.3 Expor `PUT /api/transactions/groups/{groupId}/installments` retornando a lista atualizada de parcelas
- [x] 1.4 Atualizar OpenAPI/Postman com os novos endpoints

## 2. Serviço de domínio

- [x] 2.1 Implementar `listInstallmentGroup(userId, groupId)` validando ownership e tipo `PARCELAMENTO`
- [x] 2.2 Implementar `updateInstallmentGroup(...)` aplicando valor a todas as parcelas
- [x] 2.3 Implementar aumento de quantidade (criar parcelas no fim a partir de `firstDueDate`)
- [x] 2.4 Implementar redução de quantidade (remover só do fim; rejeitar se parcela liquidada precisaria ser removida)
- [x] 2.5 Recalcular `dueDate` de todas as parcelas quando `firstDueDate` mudar e atualizar `installmentCount` nas remanescentes
- [x] 2.6 Propagar `description` e replace de `tags` em todas as parcelas; cascade de anexos/tags ao remover parcelas
- [x] 2.7 Recalcular status das parcelas não liquidadas após mutações

## 3. Testes

- [x] 3.1 Teste de integração: GET lista parcelas ordenadas e isola por usuário
- [x] 3.2 Teste: PUT altera valor em todas as parcelas
- [x] 3.3 Teste: PUT aumenta e diminui quantidade (sucesso e rejeição com liquidada no fim)
- [x] 3.4 Teste: PUT recalcula vencimentos a partir de `firstDueDate`
- [x] 3.5 Teste: `PUT /{id}` com `installment` continua rejeitado; GET/PUT em grupo não-parcelado falha

## 4. Verificação

- [x] 4.1 Rodar testes de integração do domínio financeiro afetados
- [x] 4.2 Smoke manual dos endpoints (listar → editar valor/quantidade → conferir extract)
