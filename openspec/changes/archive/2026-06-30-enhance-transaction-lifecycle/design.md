## Context

O dominio atual de transacoes possui `transactionDate`, `dueDate`, `paid`, `paidAt` e uma regra simples de recorrencia. Esse desenho nao separa claramente a data do fato financeiro, data de vencimento, data de pagamento, estado calculado da transacao e estado de uma serie recorrente.

A evolucao proposta mantem a aplicacao como dona do ciclo de vida: o usuario informa datas e acoes, mas nao informa diretamente o `status` da transacao. O status passa a ser persistido para consulta eficiente e atualizado por eventos de escrita e por um processamento diario.

## Goals / Non-Goals

**Goals:**
- Persistir `status` da transacao como valor calculado pela aplicacao.
- Adicionar `paymentDate`, `canceledAt` e `tags` ao contrato e ao modelo de transacao.
- Remover `paid` e `paidAt` do contrato publico.
- Formalizar grupos para transacoes parceladas e recorrentes.
- Permitir inativar series recorrentes para impedir novas ocorrencias.
- Permitir excluir todas as parcelas de uma compra parcelada pelo grupo.
- Atualizar diariamente os status dependentes da data atual.

**Non-Goals:**
- Permitir que o usuario envie `status` diretamente no create/update comum.
- Cancelar grupos de parcelamento; parcelamento pode ser excluido em grupo, nao cancelado.
- Remover transacoes ja geradas ao inativar uma recorrencia.
- Criar motor completo de calendario fiscal, feriados ou dias uteis.

## Decisions

### Status da transacao e derivado e persistido

O sistema armazenara `status`, mas ele sera calculado internamente. O payload comum de criacao/atualizacao nao aceitara `status`, evitando inconsistencias causadas por entrada manual.

Precedencia de calculo:

```text
Se canceledAt != null:
  CANCELADA

Senao, se paymentDate != null:
  paymentDate <= dueDate  -> PAGO
  paymentDate > dueDate   -> PAGO_COM_ATRASO

Senao, se paymentDate == null:
  hoje > dueDate           -> ATRASADA
  hoje == dueDate          -> VENCE_HOJE
  hoje < dueDate           -> A_VENCER
```

Alternativa considerada: manter `paid` boolean e calcular apenas em resposta. Isso foi rejeitado porque nao representa atraso, vencimento no dia, cancelamento e pago com atraso, alem de dificultar filtros e consultas por estado.

### Cancelamento e uma acao explicita

Transacoes canceladas continuam existindo e recebem `canceledAt`. Uma transacao com `canceledAt` preenchido sempre tem `status = CANCELADA` e nao deve ser recalculada pelo job diario.

Alternativa considerada: excluir a transacao ao cancelar. Isso foi rejeitado porque cancelamento e um estado financeiro/auditavel diferente de remocao.

### `paymentDate` substitui confirmacao booleana de pagamento

Pagamento sera representado por `paymentDate` nullable. Quando preenchida, a aplicacao define se a transacao foi paga no prazo ou com atraso comparando `paymentDate` com `dueDate`.

Alternativa considerada: manter `paidAt` como timestamp tecnico. Isso foi rejeitado porque a regra de negocio precisa da data de pagamento financeira, que pode ser diferente do instante em que a API recebeu a confirmacao.

### Tags sao dados estruturados da transacao

Tags serao representadas como uma colecao de strings associada a transacao. A implementacao pode usar tabela relacional normalizada ou colecao persistida, desde que preserve isolamento por usuario, suporte retorno no contrato e evite duplicidade acidental por transacao.

### Agrupamento separa parcelamento de recorrencia

Transacoes unicas nao precisam de grupo. Transacoes parceladas e recorrentes terao um rastreador/grupo comum.

Para parcelamento:
- a criacao gera N transacoes, uma por parcela;
- cada parcela tem `installmentNumber`, `installmentCount` e valor de parcela;
- todas compartilham o mesmo grupo;
- nao ha cancelamento de grupo parcelado;
- a acao de remocao em grupo exclui todas as parcelas daquele grupo no escopo do usuario.

Para recorrencia:
- uma serie recorrente possui status proprio `ATIVA` ou `INATIVA`;
- inativar a serie impede novas ocorrencias;
- transacoes ja criadas permanecem com seus status individuais.

Alternativa considerada: reutilizar apenas a regra de recorrencia atual para parcelamento e recorrencia. Isso foi rejeitado porque compra parcelada e serie recorrente tem operacoes diferentes: parcelamento e finito e removivel em bloco; recorrencia e uma serie ativa/inativa que gera futuras ocorrencias.

### Atualizacao diaria de status

Um job diario recalculara transacoes nao canceladas e sem pagamento cujo status dependa da data atual. Criacoes, atualizacoes de `dueDate`, alteracoes de `paymentDate` e cancelamentos tambem devem recalcular ou definir status imediatamente.

## Risks / Trade-offs

- [Status persistido pode ficar desatualizado] -> Atualizar em todos os fluxos de escrita relevantes e manter job diario idempotente.
- [Migracao de `paid/paidAt` para `status/paymentDate` pode perder semantica] -> Definir migracao explicita: registros pagos recebem `paymentDate` a partir de dado existente quando possivel e status recalculado; registros nao pagos usam `dueDate` e data da migracao.
- [Tags podem criar consultas custosas] -> Escolher persistencia indexavel se tags forem usadas em filtros.
- [Exclusao de parcelamento pode remover dados importantes] -> Restringir a acao ao escopo do usuario e exigir endpoint/acao explicita para remover o grupo inteiro.
- [Recorrencia inativa pode ser confundida com transacao cancelada] -> Manter status de serie separado do status da transacao.

## Migration Plan

1. Adicionar novos campos/tabelas mantendo compatibilidade temporaria com dados existentes.
2. Migrar dados de pagamento existentes para `paymentDate` quando houver informacao suficiente.
3. Calcular e preencher `status` para todas as transacoes existentes.
4. Atualizar API e servicos para deixar de expor/aceitar `paid` e `paidAt`.
5. Ativar job diario de recalculo de status.
6. Remover dependencias internas restantes dos campos antigos.

Rollback deve preservar os dados adicionados, mas a API antiga so podera ser restaurada com uma conversao de `status/paymentDate` para `paid/paidAt`, quando aplicavel.

## Open Questions

- `transactionDate` deve continuar representando a data do fato financeiro ou deve ser renomeada no contrato futuro para evitar ambiguidade?
- Tags serao apenas livres por transacao ou havera cadastro/reuso de tags por usuario?
- A criacao parcelada deve aceitar `amount` como total da compra ou como valor da parcela? A proposta recomenda definir explicitamente no contrato de implementacao para evitar ambiguidade.
