# invoice-import

## Purpose

Parse de PDF de fatura bancária (v1: Inter) e criação em lote de transações `DESPESA` a partir dos lançamentos revisados pelo usuário, incluindo avulsas, parcelamentos (série restante) e recorrências.

## Requirements

### Requirement: Parse de PDF de fatura por banco
O sistema MUST aceitar, do usuário autenticado, um arquivo PDF de fatura e um identificador de banco suportado, extrair os lançamentos com o parser correspondente e devolver a lista normalizada sem persistir transações nem armazenar o PDF de forma permanente.

#### Scenario: Parse bem-sucedido da fatura Inter
- **WHEN** o usuário autenticado envia `POST /api/transactions/import/parse` com `bank=INTER` e um PDF válido da fatura Inter
- **THEN** o sistema retorna HTTP 200 com uma lista de lançamentos contendo pelo menos descrição, valor, data da transação, vencimento sugerido, tipo `DESPESA` e índice de origem
- **AND** NÃO cria transações no banco de dados

#### Scenario: Lançamentos vêm da seção Despesas da fatura
- **WHEN** o parser Inter processa um PDF Inter com seção **Despesas da fatura** (em qualquer conjunto de páginas)
- **THEN** o sistema extrai lançamentos apenas dessa seção, pelo padrão das linhas (data, beneficiário, valor)
- **AND** NÃO trata como lançamento resumo/totais de cartão nem a seção **Próxima fatura** (ou equivalentes)
- **AND** NÃO depende de um intervalo fixo de números de página (o modelo de exemplo com lançamentos nas páginas 3–6 serve só como referência de layout)

#### Scenario: Vencimento sugerido da fatura
- **WHEN** o PDF Inter informa Data de Vencimento no resumo/cabeçalho
- **THEN** cada lançamento de débito retornado inclui esse vencimento como `dueDate` sugerido

#### Scenario: Banco não suportado
- **WHEN** o usuário autenticado envia o parse com um `bank` que não possui parser
- **THEN** o sistema rejeita a requisição com erro de validação (HTTP 400)

#### Scenario: Arquivo inválido
- **WHEN** o usuário autenticado envia um arquivo que não é PDF válido ou excede o tamanho máximo configurado
- **THEN** o sistema rejeita a requisição com erro de validação
- **AND** NÃO persiste o arquivo

#### Scenario: PDF sem lançamentos reconhecíveis
- **WHEN** o usuário autenticado envia um PDF aceito cujo layout não produz lançamentos pelo parser Inter
- **THEN** o sistema responde com lista vazia ou erro de negócio documentado indicando falha de leitura
- **AND** NÃO cria transações

### Requirement: Isolamento e autenticação na importação
O sistema MUST exigir autenticação (e CSRF nas mutations web) nos endpoints de importação e MUST associar qualquer criação em lote apenas ao `userId` do usuário autenticado.

#### Scenario: Não autenticado
- **WHEN** um cliente sem sessão válida chama parse ou batch
- **THEN** o sistema rejeita com HTTP 401/403 conforme o padrão de segurança da API

#### Scenario: Batch no escopo do usuário
- **WHEN** o usuário autenticado conclui um batch create com itens válidos
- **THEN** todas as transações criadas pertencem exclusivamente a esse usuário

### Requirement: Criação em lote de transações importadas
O sistema MUST permitir criar múltiplas transações `DESPESA` em uma única requisição autenticada (avulsas, parceladas ou recorrentes), aplicando as mesmas regras de validação e cálculo de status do create unitário (incluindo `dueDate` obrigatório quando aplicável e tags free-form), e MUST retornar um relatório do resultado do lote.

#### Scenario: Lote totalmente válido
- **WHEN** o usuário autenticado envia `POST /api/transactions/import/batch` com N itens válidos (descrição, valor, datas, `dueDate`, tags opcionais)
- **THEN** o sistema persiste N transações no escopo do usuário
- **AND** retorna as transações criadas (ou identificadores equivalentes) com status calculado

#### Scenario: Item inválido no lote (best-effort)
- **WHEN** o usuário autenticado envia um lote em que um ou mais itens falham na validação e os demais são válidos
- **THEN** o sistema cria as transações dos itens válidos
- **AND** inclui no relatório as falhas com índice e mensagem
- **AND** NÃO aplica status enviado pelo cliente em nenhum item

#### Scenario: Lote vazio
- **WHEN** o usuário autenticado envia um batch sem itens
- **THEN** o sistema rejeita com erro de validação

### Requirement: Batch aceita parcelamento e recorrência por item
O sistema MUST aceitar, em cada item do batch, objetos opcionais `installment` e `recurrence` compatíveis com o create unitário, repassando-os para a criação de transação, e MUST rejeitar itens que enviem ambos no mesmo item.

#### Scenario: Criar parcelamento restante via batch
- **WHEN** o usuário autenticado envia um item de batch com `installment` contendo `installmentCount`, `installmentAmount`, `firstDueDate`, `startingInstallmentNumber` e `originalInstallmentCount`
- **THEN** o sistema cria o grupo `PARCELAMENTO` com parcelas numeradas de `startingInstallmentNumber` até o fim da série restante
- **AND** persiste `installmentCount` do grupo como `originalInstallmentCount`
- **AND** retorna a primeira parcela criada da série com metadados de parcela

#### Scenario: Criar recorrência via batch
- **WHEN** o usuário autenticado envia um item de batch com `recurrence` válido e `dueDate` da despesa
- **THEN** o sistema cria o grupo `RECORRENCIA` e materializa ocorrências conforme as regras do create unitário
- **AND** retorna a transação inicial com metadados de grupo recorrente

#### Scenario: Conflito installment e recurrence no mesmo item
- **WHEN** um item do batch inclui `installment` e `recurrence` simultaneamente
- **THEN** o sistema rejeita a requisição com erro de validação

### Requirement: Tags em todas as parcelas do grupo criado no import
Quando um item de batch cria parcelamento, o sistema MUST propagar as tags informadas no item para **todas** as parcelas criadas no grupo, não apenas para a primeira.

#### Scenario: Tags aplicadas em série parcelada importada
- **WHEN** o usuário autenticado envia um item de batch parcelado com tags
- **THEN** todas as parcelas persistidas do grupo recebem as mesmas tags

### Requirement: Parser Inter extensível
O sistema MUST isolar a lógica de leitura da fatura Inter atrás de uma abstração por banco, de forma que novos parsers possam ser adicionados sem alterar o contrato externo de parse (`file` + `bank`).

#### Scenario: Seleção do parser Inter
- **WHEN** o parse é solicitado com `bank=INTER`
- **THEN** o sistema utiliza o parser específico do Inter para extrair os lançamentos
