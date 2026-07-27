## Why

O contrato atual de transacoes ainda mistura confirmacao de pagamento em `paid/paidAt` e nao formaliza tags, status derivado, cancelamento, parcelamento e agrupamento de recorrencias. A aplicacao precisa controlar esses estados de forma consistente para evitar erro do usuario, permitir acompanhamento financeiro diario e suportar acoes em grupos de transacoes.

## What Changes

- Substituir o controle booleano `paid` por um status persistido e calculado pela aplicacao.
- Adicionar `paymentDate` nullable como data de pagamento informada/registrada para a transacao.
- Adicionar `canceledAt` nullable e endpoint proprio para cancelar uma transacao individual.
- Adicionar `tags` como lista de strings no contrato de criacao, atualizacao e resposta.
- Calcular `status` internamente a partir de `canceledAt`, `paymentDate`, `dueDate` e data atual, sem aceitar `status` no payload comum do usuario.
- Adicionar processamento diario para atualizar status dependentes da data atual.
- Formalizar agrupamento de transacoes parceladas e recorrentes.
- Para transacoes parceladas, gerar e rastrear todas as parcelas por um mesmo grupo; nao permitir cancelamento do grupo, apenas exclusao de todas as parcelas do grupo.
- Para recorrencias, representar uma serie/grupo com status ativo/inativo para permitir cancelar proximas ocorrencias sem remover transacoes ja criadas.
- **BREAKING**: remover `paid` e `paidAt` do contrato publico em favor de `status`, `paymentDate` e `canceledAt`.

## Capabilities

### New Capabilities

### Modified Capabilities
- `transactions-core`: muda o ciclo de vida de transacoes financeiras, adicionando status derivado/persistido, pagamento por data, cancelamento, tags e agrupamento para parcelas/recorrencias.

## Impact

- API de transacoes: payloads de criacao/atualizacao/resposta, endpoint de cancelamento e acoes de grupo.
- Dominio financeiro: entidades de transacao, regra/serie recorrente, agrupamento de parcelas e enums de status.
- Persistencia: novas colunas/tabelas para status, `paymentDate`, `canceledAt`, tags e grupos de transacao.
- Jobs agendados: rotina diaria para recalcular status abertos.
- Testes: validacoes de status, cancelamento, tags, parcelamento, recorrencia e atualizacao diaria.
