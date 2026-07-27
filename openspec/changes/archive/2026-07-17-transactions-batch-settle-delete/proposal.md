## Why

O frontend precisa quitar e excluir várias transações de uma vez na tela Meu mês, mas a API só oferece mutações unitárias (`PUT`/`DELETE` por id). N round-trips escalam mal, dificultam feedback parcial consistente e forçam o client a reimplementar regras de escopo (recorrência, parcelamento) em cada item.

## What Changes

- Novo endpoint autenticado `POST /api/transactions/batch/settle` para liquidar (ou desfazer liquidação) um conjunto de transações do usuário, com `paymentDate` opcional compartilhado.
- Novo endpoint autenticado `POST /api/transactions/batch/delete` para excluir um conjunto de itens com escopo explícito por item (`SINGLE`, `RECURRENCE_FROM_HERE`, `INSTALLMENT_GROUP`).
- Resposta em formato de relatório best-effort (sucessos + falhas por id/índice), alinhado ao padrão do batch de importação.
- Reutilizar a lógica de domínio já existente de update/delete/from-here/installment-group; não alterar o comportamento unitário.
- Documentar os endpoints no OpenAPI/Swagger.

## Capabilities

### New Capabilities

- `transactions-batch-ops`: quitação e exclusão em lote de transações com relatório best-effort, isolamento por usuário e escopos de exclusão.

### Modified Capabilities

- `transactions-core`: nenhuma mudança de requisito unitário — o batch reutiliza as regras já definidas (pagamento via `paymentDate`, delete, from-here, exclusão de grupo parcelado). Listado aqui apenas como dependência de domínio; delta formal fica na capability nova.

## Impact

- Controller/service: `TransactionController`, `TransactionService` (ou serviço dedicado de batch).
- DTOs: request/response de settle e delete em lote (ids, escopos, `paymentDate`, failures).
- Segurança: autenticação + CSRF web + isolamento por `userId` (mesmo padrão das mutations atuais).
- Clientes: frontend Meu mês (change `meu-mes-batch-settle-delete`); mobile pode consumir depois.
- OpenAPI e testes de integração do domínio de transações.
