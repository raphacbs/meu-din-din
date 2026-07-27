## ADDED Requirements

### Requirement: Listar parcelas de um grupo parcelado
O sistema MUST permitir que o usuário autenticado consulte todas as transações de um grupo `PARCELAMENTO` do seu escopo via `GET /api/transactions/groups/{groupId}/installments`, retornando a lista ordenada por `installmentNumber` ascendente no envelope padrão da API.

#### Scenario: Listar parcelas do próprio grupo
- **WHEN** o usuário autenticado solicita as parcelas de um `groupId` de tipo `PARCELAMENTO` pertencente ao seu escopo
- **THEN** o sistema retorna todas as parcelas do grupo ordenadas por número da parcela, cada uma no shape de `TransactionResponse`

#### Scenario: Grupo inexistente ou de outro usuário
- **WHEN** o usuário solicita parcelas de um grupo inexistente ou fora do seu escopo
- **THEN** o sistema responde com não encontrado sem vazar dados de outros usuários

#### Scenario: Grupo não é parcelamento
- **WHEN** o usuário solicita parcelas de um grupo que não é `PARCELAMENTO`
- **THEN** o sistema rejeita a operação com erro de validação

### Requirement: Atualizar compra parcelada como grupo
O sistema MUST permitir atualizar um grupo `PARCELAMENTO` do escopo do usuário via `PUT /api/transactions/groups/{groupId}/installments`, aplicando valor da parcela, quantidade, primeiro vencimento, descrição e tags ao grupo conforme as regras de impacto. O sistema MUST retornar a lista atualizada de parcelas após o sucesso. O sistema MUST NOT aceitar atualização estrutural de parcelamento via `PUT /api/transactions/{id}` com objeto `installment`.

#### Scenario: Alterar valor da parcela no grupo
- **WHEN** o usuário envia um novo `installmentAmount` válido para o grupo
- **THEN** o sistema atualiza o `amount` de todas as parcelas do grupo para o novo valor
- **AND** recalcula o status das parcelas não liquidadas quando aplicável
- **AND** retorna a lista atualizada de parcelas

#### Scenario: Aumentar quantidade de parcelas
- **WHEN** o usuário aumenta `installmentCount` para um valor válido maior que o atual
- **THEN** o sistema cria as parcelas adicionais no fim da série com vencimentos mensais a partir de `firstDueDate`
- **AND** atualiza `installmentCount` em todas as parcelas remanescentes
- **AND** retorna a lista atualizada incluindo as novas parcelas

#### Scenario: Diminuir quantidade removendo apenas parcelas abertas do fim
- **WHEN** o usuário reduz `installmentCount` e as parcelas excedentes no fim da série não estão liquidadas (`PAGO` ou `PAGO_COM_ATRASO`)
- **THEN** o sistema remove essas parcelas excedentes (incluindo tags e anexos associados)
- **AND** atualiza `installmentCount` nas parcelas restantes
- **AND** retorna a lista atualizada

#### Scenario: Recusar redução que exigiria remover parcela liquidada
- **WHEN** o usuário reduz `installmentCount` de forma que seria necessário remover uma parcela liquidada
- **THEN** o sistema rejeita a operação com erro de validação
- **AND** não remove nem altera as parcelas existentes

#### Scenario: Recalcular vencimentos a partir do primeiro vencimento
- **WHEN** o usuário envia um novo `firstDueDate` válido
- **THEN** o sistema redefine o `dueDate` de cada parcela como `firstDueDate` mais `(installmentNumber - 1)` meses
- **AND** recalcula o status das parcelas não liquidadas

#### Scenario: Propagar descrição e tags
- **WHEN** o usuário envia `description` e `tags` no update do grupo
- **THEN** o sistema aplica a descrição a todas as parcelas
- **AND** substitui as tags de todas as parcelas pelas tags informadas (ou remove todas se a lista for vazia/ausente conforme a convenção de replace do domínio)

#### Scenario: Rejeitar update em grupo que não é parcelamento
- **WHEN** o usuário tenta atualizar um grupo que não é `PARCELAMENTO`
- **THEN** o sistema rejeita a operação com erro de validação

#### Scenario: Update individual continua sem installment
- **WHEN** o usuário envia `PUT /api/transactions/{id}` com objeto `installment` no body
- **THEN** o sistema continua rejeitando a operação com erro de validação
