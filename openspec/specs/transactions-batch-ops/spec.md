# transactions-batch-ops

## Purpose

Quitação e exclusão em lote de transações financeiras via endpoints dedicados, com relatório best-effort por item, isolamento por usuário e escopos de exclusão explícitos.

## Requirements

### Requirement: Liquidação em lote de transações
O sistema MUST permitir que o usuário autenticado liquide ou desfaça a liquidação de múltiplas transações do seu escopo em uma única requisição `POST /api/transactions/batch/settle`, recebendo uma lista de ids e um `paymentDate` (data ou nulo). O sistema MUST aplicar as mesmas regras de cálculo de status do update unitário (`paymentDate` vs `dueDate`). O sistema MUST processar o lote em modo best-effort e retornar relatório com ids processados com sucesso e falhas por id. O sistema MUST rejeitar lote vazio ou com mais itens que o limite máximo configurado (padrão 100).

#### Scenario: Liquidar lote válido
- **WHEN** o usuário autenticado envia `POST /api/transactions/batch/settle` com N ids do seu escopo e `paymentDate` válido
- **THEN** o sistema persiste `paymentDate` em cada transação elegível
- **AND** recalcula o status (`PAGO` ou `PAGO_COM_ATRASO`)
- **AND** retorna HTTP 200 com esses ids em `succeeded`

#### Scenario: Desfazer liquidação em lote
- **WHEN** o usuário autenticado envia settle em lote com `paymentDate` nulo para transações pagas do seu escopo
- **THEN** o sistema limpa `paymentDate` nessas transações
- **AND** recalcula o status conforme `dueDate` e a data atual
- **AND** inclui os ids em `succeeded`

#### Scenario: Item inexistente ou fora do escopo
- **WHEN** o lote contém um id inexistente ou de outro usuário e demais ids válidos
- **THEN** o sistema processa os ids válidos do usuário
- **AND** inclui o id inválido em `failures` com mensagem
- **AND** NÃO altera dados de outros usuários

#### Scenario: Transação cancelada no lote
- **WHEN** um id do lote refere-se a transação `CANCELADA` do usuário
- **THEN** o sistema NÃO altera essa transação
- **AND** a inclui em `failures`

#### Scenario: Lote vazio
- **WHEN** o usuário envia settle sem ids
- **THEN** o sistema rejeita com erro de validação (HTTP 400)

#### Scenario: Lote acima do limite
- **WHEN** o usuário envia mais ids que o limite máximo permitido
- **THEN** o sistema rejeita com erro de validação (HTTP 400)
- **AND** NÃO processa nenhum item

#### Scenario: Não autenticado
- **WHEN** um cliente sem sessão válida chama settle em lote
- **THEN** o sistema rejeita com HTTP 401/403 conforme o padrão de segurança da API

### Requirement: Exclusão em lote de transações
O sistema MUST permitir excluir múltiplas transações do escopo do usuário autenticado via `POST /api/transactions/batch/delete`, com lista de itens `{ id, scope }` onde `scope` é `SINGLE`, `RECURRENCE_FROM_HERE` ou `INSTALLMENT_GROUP`. Cada item MUST reutilizar a semântica do endpoint unitário correspondente. O sistema MUST processar em best-effort, deduplicar exclusões de `INSTALLMENT_GROUP` pelo mesmo `groupId`, e retornar `succeeded`/`failures`. O sistema MUST rejeitar lote vazio ou acima do limite máximo.

#### Scenario: Excluir ocorrências avulsas em lote
- **WHEN** o usuário envia itens com `scope` `SINGLE` para transações avulsas do seu escopo
- **THEN** o sistema remove cada transação correspondente
- **AND** retorna os ids em `succeeded`

#### Scenario: Excluir recorrência a partir daqui em lote
- **WHEN** o usuário envia um item com `scope` `RECURRENCE_FROM_HERE` para uma ocorrência `RECORRENCIA` do seu escopo
- **THEN** o sistema remove a ocorrência e as futuras conforme a regra do endpoint from-here
- **AND** inclui o id alvo em `succeeded`

#### Scenario: Excluir grupo parcelado em lote
- **WHEN** o usuário envia um item com `scope` `INSTALLMENT_GROUP` para uma parcela `PARCELAMENTO` do seu escopo
- **THEN** o sistema remove todas as parcelas do grupo
- **AND** inclui o id informado em `succeeded`

#### Scenario: Deduplicar mesmo grupo parcelado
- **WHEN** o lote contém dois ids do mesmo grupo com `INSTALLMENT_GROUP`
- **THEN** o sistema exclui o grupo uma única vez
- **AND** marca ambos os ids como sucesso (ou o segundo como sucesso sem reprocessar)

#### Scenario: Escopo incompatível com o tipo do grupo
- **WHEN** o usuário envia `INSTALLMENT_GROUP` para uma transação que não é `PARCELAMENTO`, ou `RECURRENCE_FROM_HERE` para uma que não é `RECORRENCIA`
- **THEN** o sistema NÃO remove a transação por aquele item
- **AND** inclui o id em `failures`

#### Scenario: Falha parcial na exclusão
- **WHEN** parte dos itens é válida e parte falha
- **THEN** o sistema aplica as exclusões válidas
- **AND** retorna HTTP 200 com `succeeded` e `failures`

#### Scenario: Lote de exclusão vazio
- **WHEN** o usuário envia delete batch sem itens
- **THEN** o sistema rejeita com erro de validação (HTTP 400)

#### Scenario: Não autenticado no delete batch
- **WHEN** um cliente sem sessão válida chama delete em lote
- **THEN** o sistema rejeita com HTTP 401/403 conforme o padrão de segurança da API
