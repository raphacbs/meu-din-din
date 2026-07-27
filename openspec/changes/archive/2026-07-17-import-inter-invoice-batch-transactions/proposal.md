## Why

Cadastrar manualmente dezenas de lançamentos de uma fatura de cartão é lento e propenso a erro. A fatura do Banco Inter em PDF já contém os lançamentos; o backend precisa extrair esses itens e permitir persistir em lote as transações que o usuário confirmar no frontend.

## What Changes

- Novo endpoint autenticado para receber o PDF da fatura + identificador do banco (inicialmente `INTER`) e devolver a lista de lançamentos detectados (descrição, valor, datas sugeridas, tags vazias ou inferidas).
- Novo endpoint autenticado para criar transações em lote a partir de uma lista de payloads alinhados ao upsert de transação avulsa (`DESPESA` com `dueDate` obrigatório).
- Parser específico do layout da fatura Inter (PDF); sem IA nesta entrega — o banco é informado pelo cliente; no futuro a identificação do banco/lançamentos poderá ser automática.
- Validação de arquivo (tipo PDF, tamanho máximo), autenticação/CSRF e isolamento por `userId` iguais aos demais endpoints financeiros.
- Sem alteração **BREAKING** nos endpoints existentes de create/update unitário.

## Capabilities

### New Capabilities

- `invoice-import`: parse de PDF de fatura por banco (Inter na v1) e criação em lote de transações a partir dos lançamentos revisados pelo usuário.

### Modified Capabilities

<!-- Nenhuma — create unitário e regras de `transactions-core` permanecem; batch reutiliza as mesmas validações de persistência. -->

## Impact

- Backend: novos controller/service/DTOs sob `/api/transactions/import` (ou similar); dependência de biblioteca PDF (ex.: PDFBox); parser Inter.
- Reutiliza `TransactionService.create` / regras de tags e `dueDate` para cada item do lote.
- Frontend (change separada em `meu-din-din-front`): upload, revisão e envio do lote — depende destes endpoints.
- Sem mudança no fluxo de anexos existentes (metadados JSON) nem na change outbound `alerts-and-pdf-followup`.
