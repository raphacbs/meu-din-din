## 1. Modelo e Contrato

- [x] 1.1 Adicionar `endDate` ao `RecurrenceRequest` e validar que `intervalCount` continua positivo.
- [x] 1.2 Exigir `dueDate` quando `recurrence` estiver presente, tanto para `DESPESA` quanto para `RECEITA`.
- [x] 1.3 Adicionar campos de persistencia na regra de recorrencia para `endDate` e horizonte efetivo de geracao.
- [x] 1.4 Criar migracao Flyway para os novos campos de `recurrence_rule` com preenchimento seguro para regras existentes.
- [x] 1.5 Atualizar `RecurrenceRuleEntity` e repositorios para consultar series com ocorrencias pendentes dentro do horizonte efetivo.

## 2. Geracao de Ocorrencias

- [x] 2.1 Implementar utilitario de calculo da proxima data por `frequency` e `intervalCount`.
- [x] 2.2 Implementar servico de materializacao que cria ocorrencias ate o limite efetivo da serie.
- [x] 2.3 Copiar tipo, valor, descricao, grupo, regra e tags da transacao template para cada ocorrencia gerada.
- [x] 2.4 Derivar `transactionDate` das ocorrencias preservando o deslocamento entre `transactionDate` e `dueDate` da transacao inicial.
- [x] 2.5 Calcular status inicial de cada ocorrencia materializada com a data atual e `paymentDate` nulo.
- [x] 2.6 Atualizar `nextOccurrenceDate` para a primeira data posterior ao limite materializado.
- [x] 2.7 Evitar duplicidade de ocorrencias por usuario, grupo recorrente e `dueDate`.

## 3. Fluxos de Transacao

- [x] 3.1 Alterar criacao de transacao recorrente para criar regra, grupo, transacao inicial e ocorrencias futuras em uma unica transacao.
- [x] 3.2 Garantir que series com `endDate` preenchido gerem ocorrencias com `dueDate <= endDate`, incluindo a data final.
- [x] 3.3 Garantir que series sem `endDate` usem `dueDate.plusYears(1)` como horizonte efetivo.
- [x] 3.4 Preservar o comportamento de inativacao de serie sem remover ou alterar transacoes ja materializadas.
- [x] 3.5 Revisar impacto em projecoes para evitar somar novamente recorrencias que agora ja foram materializadas.

## 4. Job Diario

- [x] 4.1 Criar job agendado diario para buscar series recorrentes `ATIVA` com `nextOccurrenceDate` dentro do horizonte efetivo.
- [x] 4.2 Reutilizar o servico de materializacao no job para criar apenas ocorrencias faltantes.
- [x] 4.3 Garantir idempotencia do job em reexecucoes, falhas parciais e series ja materializadas.
- [x] 4.4 Expor cron configuravel por propriedade da aplicacao.
- [x] 4.5 Registrar logs com quantidade de series avaliadas e ocorrencias criadas.

## 5. Testes

- [x] 5.1 Cobrir criacao recorrente com `endDate` inclusivo criando a ocorrencia na data final.
- [x] 5.2 Cobrir criacao recorrente sem `endDate` gerando ate `dueDate.plusYears(1)`.
- [x] 5.3 Cobrir rejeicao de recorrencia sem `dueDate` para `DESPESA` e `RECEITA`.
- [x] 5.4 Cobrir atualizacao de `nextOccurrenceDate` apos materializacao inicial.
- [x] 5.5 Cobrir job diario criando ocorrencias faltantes para serie ativa.
- [x] 5.6 Cobrir job diario nao criando ocorrencias para serie inativa.
- [x] 5.7 Cobrir idempotencia para nao duplicar transacoes do mesmo grupo e `dueDate`.
- [x] 5.8 Ajustar testes de projecao conforme a nova materializacao.
- [x] 5.9 Executar a suite automatizada relevante.
