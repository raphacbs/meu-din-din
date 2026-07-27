## MODIFIED Requirements

### Requirement: CRUD de transacoes financeiras
O sistema MUST permitir criar, consultar, atualizar e remover transacoes financeiras dos tipos `DESPESA` e `RECEITA`, sempre associadas ao usuario autenticado, incluindo `paymentDate` nullable, `dueDate`, `tags` e `status` calculado pela aplicacao.

#### Scenario: Criacao de despesa
- **WHEN** o usuario autenticado envia uma nova transacao com tipo `DESPESA`, valor, data da transacao, vencimento, data de pagamento opcional e tags opcionais
- **THEN** o sistema persiste a transacao no escopo do proprio usuario, calcula o status sem aceitar status no payload e retorna o recurso criado

#### Scenario: Atualizacao de receita
- **WHEN** o usuario autenticado altera valor, descricao, vencimento, data de pagamento ou tags de uma transacao `RECEITA` existente no seu escopo
- **THEN** o sistema atualiza apenas os campos permitidos, recalcula o status quando aplicavel e retorna o estado atualizado

### Requirement: Recorrencia de transacoes
O sistema MUST suportar recorrencia para transacoes, incluindo periodicidade, proxima ocorrencia planejada e uma serie recorrente com estado `ATIVA` ou `INATIVA`.

#### Scenario: Configuracao de recorrencia mensal
- **WHEN** o usuario cria uma transacao com recorrencia mensal
- **THEN** o sistema registra a serie recorrente ativa, vincula a transacao ao grupo da serie e torna a proxima ocorrencia disponivel para processamento de projecao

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

## ADDED Requirements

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

### Requirement: Agrupamento de transacoes recorrentes
O sistema MUST permitir rastrear transacoes recorrentes por uma serie/grupo com status proprio `ATIVA` ou `INATIVA`.

#### Scenario: Criar serie recorrente
- **WHEN** o usuario cria uma transacao recorrente com frequencia valida
- **THEN** o sistema cria uma serie recorrente ativa, vincula a transacao inicial a serie e usa a serie para controlar proximas ocorrencias

#### Scenario: Inativar serie recorrente
- **WHEN** o usuario solicita o cancelamento das proximas recorrencias de uma serie no seu escopo
- **THEN** o sistema define a serie como `INATIVA` e nao gera novas transacoes para essa serie

#### Scenario: Transacoes existentes permanecem apos inativacao
- **WHEN** uma serie recorrente e inativada
- **THEN** o sistema mantem as transacoes ja criadas e nao altera seus status individuais por causa da inativacao da serie
