## Purpose

Domínio central de transações financeiras com status calculado, recorrência, pagamento por data, cancelamento, tags, parcelamento, agrupamento de séries e anexos.

## Requirements

### Requirement: CRUD de transacoes financeiras
O sistema MUST permitir criar, consultar, atualizar e remover transacoes financeiras dos tipos `DESPESA` e `RECEITA`, sempre associadas ao usuario autenticado, incluindo `paymentDate` nullable, `dueDate`, `tags` e `status` calculado pela aplicacao.

#### Scenario: Criacao de despesa
- **WHEN** o usuario autenticado envia uma nova transacao com tipo `DESPESA`, valor, data da transacao, vencimento, data de pagamento opcional e tags opcionais
- **THEN** o sistema persiste a transacao no escopo do proprio usuario, calcula o status sem aceitar status no payload e retorna o recurso criado

#### Scenario: Atualizacao de receita
- **WHEN** o usuario autenticado altera valor, descricao, vencimento, data de pagamento ou tags de uma transacao `RECEITA` existente no seu escopo
- **THEN** o sistema atualiza apenas os campos permitidos, recalcula o status quando aplicavel e retorna o estado atualizado

### Requirement: Recorrencia de transacoes
O sistema MUST suportar recorrencia para transacoes, incluindo periodicidade, proxima ocorrencia planejada, data fim opcional inclusiva, materializacao de ocorrencias futuras e uma serie recorrente com estado `ATIVA` ou `INATIVA`.

#### Scenario: Configuracao de recorrencia mensal com fim informado
- **WHEN** o usuario cria uma transacao com recorrencia mensal, `dueDate`, `endDate` e intervalo validos
- **THEN** o sistema registra a serie recorrente ativa, vincula a transacao inicial ao grupo da serie e cria ocorrencias futuras ate `endDate`, incluindo uma ocorrencia quando a data calculada for igual a `endDate`

#### Scenario: Configuracao de recorrencia sem fim informado
- **WHEN** o usuario cria uma transacao recorrente com `endDate` nulo
- **THEN** o sistema gera ocorrencias ate `dueDate.plusYears(1)` da transacao inicial e registra esse limite como horizonte efetivo da serie

#### Scenario: Recorrencia exige vencimento
- **WHEN** o usuario cria uma transacao recorrente sem `dueDate`, independentemente do tipo da transacao
- **THEN** o sistema rejeita a criacao com erro de validacao

#### Scenario: Proxima ocorrencia apos materializacao inicial
- **WHEN** o sistema conclui a materializacao inicial de uma serie recorrente
- **THEN** o sistema atualiza `nextOccurrenceDate` para a primeira data calculada posterior ao limite de geracao da serie

#### Scenario: Inativacao de recorrencia
- **WHEN** o usuario inativa uma serie recorrente existente no seu escopo
- **THEN** o sistema marca a serie como `INATIVA`, impede novas ocorrencias e preserva as transacoes ja criadas com seus status individuais

### Requirement: Confirmacao de pagamento
O sistema MUST permitir registrar pagamento de transacoes pendentes sem alterar ownership do registro, usando `paymentDate` como data financeira do pagamento.

#### Scenario: Registrar pagamento no prazo
- **WHEN** o usuario registra `paymentDate` menor ou igual a `dueDate` em uma transacao do seu escopo
- **THEN** o sistema persiste a data de pagamento e define o status como `PAGO`

#### Scenario: Registrar pagamento com atraso
- **WHEN** o usuario registra `paymentDate` maior que `dueDate` em uma transacao do seu escopo
- **THEN** o sistema persiste a data de pagamento e define o status como `PAGO_COM_ATRASO`

### Requirement: Status calculado e persistido
O sistema MUST persistir o status da transacao e MUST calcula-lo internamente a partir de `canceledAt`, `paymentDate`, `dueDate` e data atual. O sistema MUST NOT aceitar `status` no payload comum de criacao ou atualizacao.

#### Scenario: Transacao cancelada tem precedencia
- **WHEN** uma transacao possui `canceledAt` preenchido
- **THEN** o sistema define e mantem o status como `CANCELADA`, independentemente de `paymentDate`, `dueDate` ou data atual

#### Scenario: Transacao paga no prazo
- **WHEN** uma transacao nao cancelada possui `paymentDate` menor ou igual a `dueDate`
- **THEN** o sistema define o status como `PAGO`

#### Scenario: Transacao paga com atraso
- **WHEN** uma transacao nao cancelada possui `paymentDate` maior que `dueDate`
- **THEN** o sistema define o status como `PAGO_COM_ATRASO`

#### Scenario: Transacao atrasada
- **WHEN** uma transacao nao cancelada nao possui `paymentDate` e a data atual e maior que `dueDate`
- **THEN** o sistema define o status como `ATRASADA`

#### Scenario: Transacao vence hoje
- **WHEN** uma transacao nao cancelada nao possui `paymentDate` e a data atual e igual a `dueDate`
- **THEN** o sistema define o status como `VENCE_HOJE`

#### Scenario: Transacao a vencer
- **WHEN** uma transacao nao cancelada nao possui `paymentDate` e a data atual e menor que `dueDate`
- **THEN** o sistema define o status como `A_VENCER`

### Requirement: Atualizacao diaria de status
O sistema MUST executar um processamento diario para recalcular e persistir status de transacoes cujo estado dependa da data atual.

#### Scenario: Recalculo diario de transacoes abertas
- **WHEN** o processamento diario executa
- **THEN** o sistema recalcula transacoes nao canceladas sem `paymentDate` e atualiza seus status conforme a relacao entre data atual e `dueDate`

#### Scenario: Transacoes finais nao sao alteradas pelo job diario
- **WHEN** o processamento diario encontra transacoes com status `CANCELADA`, `PAGO` ou `PAGO_COM_ATRASO`
- **THEN** o sistema preserva o status dessas transacoes

### Requirement: Cancelamento de transacao
O sistema MUST permitir cancelar uma transacao individual do proprio usuario por endpoint especifico, preenchendo `canceledAt` e status `CANCELADA`.

#### Scenario: Cancelar transacao individual
- **WHEN** o usuario cancela uma transacao existente no seu escopo
- **THEN** o sistema preenche `canceledAt`, define o status como `CANCELADA` e retorna a transacao atualizada

#### Scenario: Usuario nao cancela transacao de outro usuario
- **WHEN** o usuario tenta cancelar uma transacao fora do seu escopo
- **THEN** o sistema rejeita a operacao sem alterar a transacao

### Requirement: Tags de transacao
O sistema MUST permitir associar uma lista de tags textuais a transacoes financeiras do proprio usuario.

#### Scenario: Criar transacao com tags
- **WHEN** o usuario cria uma transacao com uma lista de tags
- **THEN** o sistema persiste as tags vinculadas a transacao e as retorna no recurso criado

#### Scenario: Atualizar tags da transacao
- **WHEN** o usuario atualiza a lista de tags de uma transacao existente no seu escopo
- **THEN** o sistema substitui as tags da transacao pela nova lista informada e retorna o estado atualizado

### Requirement: Agrupamento de compras parceladas
O sistema MUST permitir criar e rastrear compras parceladas como um grupo de transacoes finitas, onde cada parcela e uma transacao individual vinculada ao mesmo rastreador de grupo.

#### Scenario: Criar compra parcelada
- **WHEN** o usuario cria uma compra parcelada com quantidade de parcelas e valor de parcela validos
- **THEN** o sistema cria as parcelas como transacoes individuais, vincula todas ao mesmo grupo e registra numero da parcela, quantidade total de parcelas e valor de parcela

#### Scenario: Excluir compra parcelada
- **WHEN** o usuario solicita a exclusao de uma compra parcelada no seu escopo
- **THEN** o sistema remove todas as parcelas vinculadas ao grupo parcelado

#### Scenario: Parcelamento nao e cancelado
- **WHEN** o usuario tenta cancelar um grupo parcelado
- **THEN** o sistema rejeita a operacao de cancelamento de grupo e orienta o uso da exclusao do grupo parcelado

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

### Requirement: Agrupamento de transacoes recorrentes
O sistema MUST permitir rastrear transacoes recorrentes por uma serie/grupo com status proprio `ATIVA` ou `INATIVA`, compartilhado por todas as ocorrencias materializadas.

#### Scenario: Criar serie recorrente
- **WHEN** o usuario cria uma transacao recorrente com frequencia valida
- **THEN** o sistema cria uma serie recorrente ativa, vincula a transacao inicial e todas as ocorrencias materializadas a serie e usa a serie para controlar proximas ocorrencias

#### Scenario: Inativar serie recorrente
- **WHEN** o usuario solicita o cancelamento das proximas recorrencias de uma serie no seu escopo
- **THEN** o sistema define a serie como `INATIVA` e nao gera novas transacoes para essa serie

#### Scenario: Transacoes existentes permanecem apos inativacao
- **WHEN** uma serie recorrente e inativada
- **THEN** o sistema mantem as transacoes ja criadas e nao altera seus status individuais por causa da inativacao da serie

### Requirement: Materializacao diaria de recorrencias
O sistema MUST executar um processamento diario para gerar ocorrencias faltantes de series recorrentes ativas dentro do horizonte efetivo da serie.

#### Scenario: Job diario gera ocorrencias faltantes
- **WHEN** o processamento diario encontra uma serie recorrente `ATIVA` com `nextOccurrenceDate` menor ou igual ao horizonte efetivo da serie
- **THEN** o sistema cria as ocorrencias faltantes ate o horizonte efetivo e avanca `nextOccurrenceDate` para a proxima data ainda nao gerada

#### Scenario: Job diario respeita serie inativa
- **WHEN** o processamento diario encontra uma serie recorrente `INATIVA`
- **THEN** o sistema nao cria novas transacoes para essa serie

#### Scenario: Job diario nao duplica ocorrencias existentes
- **WHEN** o processamento diario e executado novamente para uma serie que ja possui transacao materializada em uma data de ocorrencia
- **THEN** o sistema preserva a transacao existente, nao cria duplicidade para o mesmo grupo e `dueDate`, e avanca a serie de forma consistente

#### Scenario: Job diario respeita fim inclusivo
- **WHEN** uma serie recorrente possui `endDate` e a proxima data calculada e igual a `endDate`
- **THEN** o sistema cria essa ocorrencia e nao cria ocorrencias com data posterior ao `endDate`

### Requirement: Anexos em transacoes
O sistema MUST permitir associar anexos metadados a transacoes financeiras do proprio usuario.

#### Scenario: Vincular anexo a transacao
- **WHEN** o usuario envia metadados de anexo para uma transacao existente no seu escopo
- **THEN** o sistema armazena a referencia do anexo vinculada a transacao

### Requirement: Extrato filtrado por data de vencimento
O sistema MUST retornar o extrato de transações do usuário autenticado filtrando e ordenando pela data efetiva de vencimento no intervalo informado. A data efetiva MUST ser `dueDate` quando presente; quando `dueDate` for nulo, o sistema MUST usar `transactionDate` como fallback. O sistema MUST aceitar o intervalo via headers `X-From-Date` e `X-To-Date` e, quando omitidos, MUST usar o padrão dos últimos 30 dias até a data atual (inclusivos).

#### Scenario: Filtra pelo vencimento no intervalo
- **WHEN** o usuario autenticado consulta o extrato com `X-From-Date` e `X-To-Date` e possui transacoes cuja `dueDate` esta dentro do intervalo, independentemente de `transactionDate` estar fora
- **THEN** o sistema inclui essas transacoes no extrato e as ordena pela data efetiva de vencimento em ordem decrescente

#### Scenario: Exclui vencimento fora do intervalo
- **WHEN** o usuario autenticado consulta o extrato com um intervalo e possui uma transacao com `dueDate` fora do intervalo, mesmo que `transactionDate` esteja dentro
- **THEN** o sistema nao inclui essa transacao no resultado do extrato

#### Scenario: Fallback quando vencimento e nulo
- **WHEN** o usuario autenticado consulta o extrato e possui uma transacao sem `dueDate` cuja `transactionDate` esta no intervalo
- **THEN** o sistema inclui essa transacao no extrato usando `transactionDate` como data efetiva

#### Scenario: Defaults de periodo
- **WHEN** o usuario autenticado consulta o extrato sem enviar `X-From-Date` nem `X-To-Date`
- **THEN** o sistema aplica o intervalo da data atual menos 30 dias ate a data atual, inclusive, sobre a data efetiva de vencimento

### Requirement: Exclusao de ocorrencia recorrente e futuras
O sistema MUST permitir excluir uma ocorrencia de serie `RECORRENCIA` e todas as ocorrencias futuras do mesmo grupo a partir da transacao informada, via endpoint dedicado (ex.: `DELETE /api/transactions/{transactionId}/recurrence/from-here`). O sistema MUST remover a ocorrencia alvo e todas as do mesmo grupo cuja data efetiva de ocorrencia (`dueDate` se presente, senao `transactionDate`) seja maior ou igual a da alvo. O sistema MUST ajustar a regra de materializacao para que o job diario nao regenera as datas removidas.

#### Scenario: Exclui alvo e futuras
- **WHEN** o usuario autenticado solicita exclusao from-here de uma transacao recorrente do seu escopo
- **THEN** o sistema remove essa transacao e todas as ocorrencias posteriores do mesmo grupo
- **AND** ocorrencias anteriores do grupo permanecem

#### Scenario: Nao rematerializa apos exclusao
- **WHEN** a exclusao from-here conclui e o processamento diario de materializacao executa depois
- **THEN** o sistema nao recria as ocorrencias removidas por essa operacao

#### Scenario: Transacao nao recorrente rejeitada
- **WHEN** o usuario solicita exclusao from-here em uma transacao sem grupo `RECORRENCIA`
- **THEN** o sistema rejeita a operacao com erro de validacao

#### Scenario: Isolamento por usuario
- **WHEN** o usuario tenta exclusao from-here em transacao fora do seu escopo
- **THEN** o sistema rejeita a operacao sem alterar dados

### Requirement: Desfazer liquidacao via paymentDate nulo
O sistema MUST permitir desfazer a liquidacao de uma transacao atualizando-a com `paymentDate` nulo. Ao limpar `paymentDate` em transacao nao cancelada, o sistema MUST recalcular e persistir o status conforme `dueDate` e a data atual (ex.: `A_VENCER`, `VENCE_HOJE` ou `ATRASADA`).

#### Scenario: Limpar paymentDate recalcula status
- **WHEN** o usuario autenticado envia `PUT` de uma transacao paga do seu escopo com `paymentDate` nulo e demais campos validos
- **THEN** o sistema remove a data de pagamento
- **AND** redefine o status para o estado pendente apropriado
- **AND** o status deixa de ser `PAGO` ou `PAGO_COM_ATRASO`

### Requirement: Vencimento obrigatorio em create e update avulso
O sistema MUST exigir `dueDate` na criacao e na atualizacao de transacoes avulsas dos tipos `DESPESA` e `RECEITA` quando o payload nao inclui objeto `installment`. O sistema MUST rejeitar create/update avulso sem `dueDate` com erro de validacao. Quando o payload inclui `installment` na criacao, o sistema MUST exigir `firstDueDate` no objeto de parcelamento e MUST NOT exigir `dueDate` no corpo raiz do upsert.

#### Scenario: Receita avulsa sem vencimento e rejeitada
- **WHEN** o usuario autenticado cria ou atualiza uma transacao `RECEITA` avulsa sem `dueDate` e sem objeto `installment`
- **THEN** o sistema rejeita a operacao com erro de validacao

#### Scenario: Despesa avulsa sem vencimento e rejeitada
- **WHEN** o usuario autenticado cria ou atualiza uma transacao `DESPESA` avulsa sem `dueDate` e sem objeto `installment`
- **THEN** o sistema rejeita a operacao com erro de validacao

#### Scenario: Receita avulsa com vencimento e aceita
- **WHEN** o usuario autenticado cria uma transacao `RECEITA` avulsa com `dueDate` valido
- **THEN** o sistema persiste a transacao com o vencimento informado e calcula o status normalmente

#### Scenario: Criacao parcelada continua usando firstDueDate
- **WHEN** o usuario autenticado cria uma compra parcelada com `installment.firstDueDate` e sem `dueDate` no corpo raiz
- **THEN** o sistema aceita a criacao e atribui vencimentos as parcelas a partir de `firstDueDate`
