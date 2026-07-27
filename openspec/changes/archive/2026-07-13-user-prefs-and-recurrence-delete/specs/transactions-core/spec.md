## ADDED Requirements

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
