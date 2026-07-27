## 1. Modelo de Dados e Migração

- [x] 1.1 Criar enum de status de transacao com `A_VENCER`, `VENCE_HOJE`, `ATRASADA`, `PAGO`, `PAGO_COM_ATRASO` e `CANCELADA`.
- [x] 1.2 Adicionar `status`, `payment_date` e `canceled_at` ao modelo e schema de transacoes.
- [x] 1.3 Definir persistencia de tags de transacao com isolamento por usuario e vinculo por transacao.
- [x] 1.4 Criar modelo de grupo de transacao para parcelamentos e recorrencias, incluindo tipo do grupo e status de serie recorrente.
- [x] 1.5 Migrar dados existentes de `paid` e `paid_at` para `payment_date` e `status` quando aplicavel.

## 2. Regra de Status

- [x] 2.1 Implementar servico/função central para calcular status por `canceledAt`, `paymentDate`, `dueDate` e data de referencia.
- [x] 2.2 Aplicar recalculo de status na criacao de transacao.
- [x] 2.3 Aplicar recalculo de status na atualizacao de `dueDate`, `paymentDate` e campos financeiros relevantes.
- [x] 2.4 Garantir que transacoes canceladas mantenham `CANCELADA` e nao sejam recalculadas para outro status.

## 3. Contrato de API de Transacoes

- [x] 3.1 Atualizar request de criacao/atualizacao para aceitar `paymentDate` e `tags`, sem aceitar `status`.
- [x] 3.2 Atualizar response de transacao para retornar `status`, `paymentDate`, `canceledAt`, `tags` e dados de grupo quando houver.
- [x] 3.3 Remover `paid` e `paidAt` do contrato publico e ajustar mapeamentos internos.
- [x] 3.4 Criar endpoint especifico para cancelar transacao individual preenchendo `canceledAt` e status `CANCELADA`.

## 4. Parcelamento

- [x] 4.1 Implementar criacao de compra parcelada gerando N transacoes vinculadas ao mesmo grupo.
- [x] 4.2 Persistir numero da parcela, quantidade total de parcelas e valor da parcela para cada transacao parcelada.
- [x] 4.3 Implementar exclusao de grupo parcelado removendo todas as parcelas do usuario.
- [x] 4.4 Bloquear cancelamento de grupo parcelado e retornar erro de validacao adequado.

## 5. Recorrencia

- [x] 5.1 Adaptar recorrencia para usar grupo/serie com status `ATIVA` ou `INATIVA`.
- [x] 5.2 Vincular transacoes recorrentes geradas ao grupo da serie.
- [x] 5.3 Implementar acao para inativar serie recorrente e impedir novas ocorrencias.
- [x] 5.4 Garantir que inativar uma serie nao altere nem remova transacoes ja criadas.

## 6. Job Diario

- [x] 6.1 Criar processamento diario idempotente para recalcular transacoes abertas sem `paymentDate`.
- [x] 6.2 Excluir do recalculo diario transacoes `CANCELADA`, `PAGO` e `PAGO_COM_ATRASO`.
- [x] 6.3 Adicionar logs/metrica basica com quantidade de transacoes avaliadas e atualizadas.

## 7. Testes e Validação

- [x] 7.1 Cobrir calculo de status para pago no prazo, pago com atraso, atrasada, vence hoje, a vencer e cancelada.
- [x] 7.2 Cobrir criacao/atualizacao sem aceitar `status` no payload.
- [x] 7.3 Cobrir persistencia e retorno de tags.
- [x] 7.4 Cobrir cancelamento individual com `canceledAt`.
- [x] 7.5 Cobrir criacao e exclusao de compra parcelada por grupo.
- [x] 7.6 Cobrir inativacao de serie recorrente preservando transacoes existentes.
- [x] 7.7 Cobrir job diario de recalculo de status.
- [x] 7.8 Executar suite de testes automatizados relevante.
