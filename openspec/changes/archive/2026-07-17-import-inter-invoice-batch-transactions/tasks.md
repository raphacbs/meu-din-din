## 1. Dependências e contrato

- [x] 1.1 Adicionar dependência de leitura de PDF (ex.: Apache PDFBox) no `pom.xml`
- [x] 1.2 Definir enum/código `InvoiceBank` (v1: `INTER`) e DTOs de request/response do parse e do batch
- [x] 1.3 Documentar no OpenAPI/SpringDoc os endpoints `POST /api/transactions/import/parse` e `POST /api/transactions/import/batch`

## 2. Parser Inter

- [x] 2.1 Criar interface `InvoicePdfParser` e registry/factory por banco
- [x] 2.2 Disponibilizar fixture `modelo-fatura-inter.pdf` nos testes (`src/test/resources` ou classpath de `main/resources`)
- [x] 2.3 Implementar `InterInvoicePdfParser` detectando a seção **Despesas da fatura** pelo conteúdo (sem hardcode de páginas); extrair vencimento do resumo; ignorar **Próxima fatura**/encargos/boleto
- [x] 2.4 Parsear linhas `Data + Beneficiário + (±) R$ valor` (data pt-BR abreviada; múltiplos cartões; pular cabeçalhos e `Total CARTÃO`)
- [x] 2.5 Mapear para DTO (`sourceIndex`, amount absoluto, `transactionDate`, `dueDate` da fatura, tags vazias; distinguir débito vs crédito `+ R$`)
- [x] 2.6 Tratar PDF inválido, banco desconhecido e zero lançamentos com erros/respostas conforme spec
- [x] 2.7 Teste com `modelo-fatura-inter.pdf` (padrão de linhas) + casos sintéticos em que a seção de despesas começa em outras páginas; garantir que “Próxima fatura” não vira lançamento

## 3. Endpoint de parse

- [x] 3.1 Implementar controller multipart autenticado com validação de tipo/tamanho do arquivo
- [x] 3.2 Garantir que o PDF não seja persistido após o processamento
- [x] 3.3 Testes de integração/unitários: Inter ok, banco inválido, arquivo inválido, lista vazia

## 4. Endpoint de batch create

- [x] 4.1 Implementar serviço de lote reutilizando `TransactionService.create` / validações de despesa avulsa
- [x] 4.2 Retornar relatório best-effort (`created` + `failures` com índice e mensagem)
- [x] 4.3 Rejeitar lote vazio; não aceitar `status` no payload dos itens
- [x] 4.4 Testes: lote válido, item inválido parcial, não autenticado, isolamento por `userId`

## 5. Segurança e limites

- [x] 5.1 Confirmar CSRF/JWT iguais aos demais POSTs para multipart e JSON
- [x] 5.2 Aplicar limites configuráveis de tamanho de PDF e quantidade máxima de itens no batch
