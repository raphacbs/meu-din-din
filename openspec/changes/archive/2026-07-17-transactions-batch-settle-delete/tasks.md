## 1. Contratos e DTOs

- [x] 1.1 Criar DTOs de request/response para settle em lote (`ids`, `paymentDate`, `succeeded`, `failures`)
- [x] 1.2 Criar DTOs de request/response para delete em lote (`items[{ id, scope }]`, `succeeded`, `failures`)
- [x] 1.3 Definir enum/constante de escopo: `SINGLE`, `RECURRENCE_FROM_HERE`, `INSTALLMENT_GROUP`
- [x] 1.4 Validar lote vazio e limite máximo (padrão 100) com HTTP 400

## 2. Serviço de domínio

- [x] 2.1 Implementar settle em lote reutilizando lógica de `paymentDate` + cálculo de status; best-effort por id; cancelada/fora de escopo → failure
- [x] 2.2 Implementar delete em lote despachando por escopo para delete unitário / from-here / delete installment group
- [x] 2.3 Deduplicar `INSTALLMENT_GROUP` pelo mesmo `groupId` no mesmo request
- [x] 2.4 Garantir isolamento por `userId` em todas as mutações do lote

## 3. API HTTP

- [x] 3.1 Expor `POST /api/transactions/batch/settle` no `TransactionController` (auth + CSRF como demais mutations)
- [x] 3.2 Expor `POST /api/transactions/batch/delete` no mesmo controller
- [x] 3.3 Documentar no OpenAPI/Swagger (schemas e exemplos de relatório)

## 4. Testes

- [x] 4.1 Testes de integração: settle lote válido, desfazer com `paymentDate` null, item cancelado, id fora do escopo, lote vazio, acima do limite
- [x] 4.2 Testes de integração: delete `SINGLE`, `RECURRENCE_FROM_HERE`, `INSTALLMENT_GROUP`, dedupe de grupo, escopo incompatível, falha parcial
- [x] 4.3 Verificar que endpoints unitários existentes não regrediram
