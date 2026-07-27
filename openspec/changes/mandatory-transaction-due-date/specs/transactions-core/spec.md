## ADDED Requirements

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
