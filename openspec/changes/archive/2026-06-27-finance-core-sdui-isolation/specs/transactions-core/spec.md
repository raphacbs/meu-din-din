## ADDED Requirements

### Requirement: CRUD de transacoes financeiras
O sistema MUST permitir criar, consultar, atualizar e remover transacoes financeiras dos tipos `DESPESA` e `RECEITA`, sempre associadas ao usuario autenticado.

#### Scenario: Criacao de despesa
- **WHEN** o usuario autenticado envia uma nova transacao com tipo `DESPESA`, valor e data
- **THEN** o sistema persiste a transacao no escopo do proprio usuario e retorna o recurso criado

#### Scenario: Atualizacao de receita
- **WHEN** o usuario autenticado altera valor ou descricao de uma transacao `RECEITA` existente no seu escopo
- **THEN** o sistema atualiza apenas os campos permitidos e retorna o estado atualizado

### Requirement: Recorrencia de transacoes
O sistema MUST suportar recorrencia para transacoes, incluindo periodicidade e proxima ocorrencia planejada.

#### Scenario: Configuracao de recorrencia mensal
- **WHEN** o usuario cria uma transacao com recorrencia mensal
- **THEN** o sistema registra a regra de repeticao e torna a proxima ocorrencia disponivel para processamento de projecao

### Requirement: Confirmacao de pagamento
O sistema MUST permitir confirmar pagamento de transacoes pendentes sem alterar ownership do registro.

#### Scenario: Confirmar despesa pendente
- **WHEN** o usuario confirma o pagamento de uma despesa pendente do seu escopo
- **THEN** o sistema marca a transacao como paga e registra a data de confirmacao

### Requirement: Anexos em transacoes
O sistema MUST permitir associar anexos metadados a transacoes financeiras do proprio usuario.

#### Scenario: Vincular anexo a transacao
- **WHEN** o usuario envia metadados de anexo para uma transacao existente no seu escopo
- **THEN** o sistema armazena a referencia do anexo vinculada a transacao
