## Why

O frontend precisa editar compras parceladas com visão do grupo inteiro (lista de parcelas) e aplicar mudanças de valor/quantidade a **todas** as parcelas do grupo. Hoje só existe exclusão do grupo (`DELETE .../groups/{groupId}/installments`); não há listagem nem atualização do parcelamento, e o `PUT /api/transactions/{id}` rejeita `installment` no payload.

## What Changes

- Novo `GET /api/transactions/groups/{groupId}/installments` para listar todas as parcelas do grupo no escopo do usuário autenticado.
- Novo `PUT /api/transactions/groups/{groupId}/installments` para atualizar o parcelamento como um todo (valor da parcela, quantidade, primeiro vencimento, descrição/tags comuns), recalculando/criando/removendo parcelas conforme a nova quantidade.
- Regras explícitas de impacto: alteração de valor afeta **todas** as parcelas do grupo; alteração de quantidade cria ou remove parcelas no fim da série, sem apagar parcelas já liquidadas.
- Documentação OpenAPI/Postman alinhada aos novos endpoints.
- Sem **BREAKING** em contratos existentes: `PUT /{id}` continua rejeitando `installment`; exclusão do grupo permanece.

## Capabilities

### New Capabilities

- _(nenhuma — evolui o domínio já coberto por `transactions-core`)_

### Modified Capabilities

- `transactions-core`: adicionar requisitos de consulta e atualização de grupo de parcelamento (listar parcelas; atualizar valor/quantidade/primeiro vencimento com regras de impacto no grupo).

## Impact

- `TransactionController`, `TransactionService`, DTOs de request/response de grupo.
- Repositório já possui `findByTransactionGroupIdAndUserId` — reutilizar.
- Testes de integração de domínio financeiro.
- Frontend (change separada): Drawer de edição com lista do grupo + aviso de impacto antes do `PUT` de grupo.
