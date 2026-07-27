## Context

O dominio atual registra uma `recurrence_rule` quando uma transacao recorrente e criada, mas persiste apenas a transacao inicial. A regra fica disponivel para projecao e para controle da serie recorrente, enquanto o extrato e as consultas de transacoes nao recebem as ocorrencias futuras como registros financeiros reais.

Essa mudanca transforma a recorrencia em uma serie materializada: a criacao gera transacoes futuras ate um limite definido, e um job diario completa series ativas quando houver ocorrencias faltantes dentro do horizonte permitido.

## Goals / Non-Goals

**Goals:**

- Gerar transacoes recorrentes futuras como `transaction_entry` reais, vinculadas ao mesmo grupo recorrente.
- Usar `dueDate` como ancora obrigatoria de qualquer serie recorrente, inclusive para `RECEITA`.
- Aceitar `endDate` opcional na recorrencia e trata-lo como data inclusiva.
- Para series sem `endDate`, limitar a geracao inicial a `dueDate.plusYears(1)`.
- Persistir informacao suficiente para o job diario saber ate onde pode gerar uma serie sem recalcular ambiguamente o limite original.
- Garantir que o job diario seja idempotente e respeite series `INATIVA`.

**Non-Goals:**

- Criar motor de calendario com dias uteis, feriados ou ajuste automatico de vencimento.
- Remover ou alterar transacoes ja materializadas quando a serie for inativada.
- Estender automaticamente series sem `endDate` para alem do horizonte original de um ano.
- Recalcular historico de recorrencias ja existentes fora do escopo desta mudanca, exceto por migracao segura de campos novos.

## Decisions

### `dueDate` e a ancora da serie

Transacoes recorrentes MUST informar `dueDate`, independentemente do tipo. A recorrencia representa compromissos financeiros por vencimento; portanto, `transactionDate` continua descrevendo o fato financeiro da transacao, mas nao define o calendario da serie.

Alternativa considerada: usar `transactionDate` para receitas e `dueDate` para despesas. Isso foi rejeitado porque criaria duas semanticas de recorrencia no mesmo contrato e dificultaria a materializacao uniforme.

### `endDate` inclusivo e horizonte persistido

O payload `recurrence` passa a aceitar `endDate`. Quando informado, o sistema gera ocorrencias com `dueDate <= endDate`. Se `endDate` for nulo, o limite de geracao da serie sera `dueDate.plusYears(1)` da transacao inicial.

Para evitar ambiguidade no job diario, a regra deve persistir um limite efetivo de geracao, por exemplo `generation_until_date`. Esse campo pode receber `endDate` quando informado ou `initialDueDate.plusYears(1)` quando nulo. O `endDate` publico continua representando o fim informado pelo usuario; o limite efetivo representa ate onde o sistema esta autorizado a materializar.

Alternativa considerada: recalcular o limite diariamente a partir de `LocalDate.now().plusYears(1)`. Isso foi rejeitado porque transformaria series sem fim explicito em series continuamente estendidas, diferente da regra acordada de usar a `dueDate` da transacao como referencia.

### Materializacao reutiliza dados da transacao inicial

A transacao inicial funciona como template da serie para tipo, valor, descricao e tags. Cada ocorrencia gerada deve:

- compartilhar o mesmo usuario, grupo recorrente e regra de recorrencia;
- receber `dueDate` igual a data calculada da ocorrencia;
- receber `transactionDate` ajustado pela mesma diferenca entre `transactionDate` e `dueDate` da transacao inicial, para preservar a relacao entre fato financeiro e vencimento;
- iniciar sem `paymentDate` e com status calculado pela data atual;
- copiar tags da transacao inicial.

Alternativa considerada: manter todas as ocorrencias com a mesma `transactionDate` inicial. Isso foi rejeitado porque criaria registros futuros com data do fato financeiro antiga, distorcendo extrato e projecoes por data.

### `nextOccurrenceDate` avanca apos materializacao

`nextOccurrenceDate` deve apontar para a proxima data ainda nao gerada. A criacao inicial gera todas as ocorrencias ate o limite efetivo e entao atualiza `nextOccurrenceDate` para a primeira data posterior ao limite. O job diario so gera quando `nextOccurrenceDate <= generationUntilDate` e a serie esta `ATIVA`.

### Job diario idempotente

O job diario deve buscar series recorrentes ativas com `nextOccurrenceDate <= generationUntilDate`, gerar ocorrencias faltantes em loop e avancar `nextOccurrenceDate` a cada ocorrencia criada. Para evitar duplicidade em reexecucoes ou falhas parciais, a implementacao deve verificar se ja existe transacao do mesmo usuario, grupo e `dueDate` antes de inserir, e preferencialmente reforcar isso com consulta/restricao de unicidade quando viavel.

## Risks / Trade-offs

- [Series longas podem criar muitas transacoes] -> Limitar series sem `endDate` a um ano e validar frequencias/intervalos positivos.
- [Job duplicar ocorrencias em retry ou concorrencia] -> Tornar a geracao idempotente por grupo e `dueDate`, dentro de transacao.
- [Mudanca em `transactionDate` das ocorrencias pode surpreender] -> Derivar a data mantendo o deslocamento original entre `transactionDate` e `dueDate`.
- [Receitas recorrentes existentes sem `dueDate`] -> Aplicar a obrigatoriedade apenas para criacao/atualizacao com `recurrence`; migracao deve aceitar dados antigos sem quebrar leitura.

## Migration Plan

- Adicionar campos novos em `recurrence_rule`, incluindo `end_date` e `generation_until_date` ou equivalente.
- Para regras existentes, preencher `generation_until_date` com `next_occurrence_date.plusYears(1)` como valor conservador se nao houver transacao template confiavel; quando houver transacao vinculada com `dueDate`, usar `dueDate.plusYears(1)`.
- Implantar a logica de materializacao e o job diario depois que a migracao estiver aplicada.
- Rollback funcional: desabilitar o job por configuracao e manter transacoes ja geradas como registros financeiros normais.

## Open Questions

- Ao atualizar uma transacao recorrente existente, a alteracao deve afetar apenas a transacao editada, ocorrencias futuras ainda nao pagas, ou criar uma nova serie? A implementacao inicial pode manter o comportamento atual de update individual e tratar alteracao em serie como trabalho futuro.
