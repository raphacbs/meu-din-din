## MODIFIED Requirements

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

## ADDED Requirements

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
