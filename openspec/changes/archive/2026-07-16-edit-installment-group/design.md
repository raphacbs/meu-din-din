## Context

Compras parceladas (`TransactionGroupType.PARCELAMENTO`) já são criadas como N transações ligadas ao mesmo `transaction_group`, com `installmentNumber` / `installmentCount`. A API expõe exclusão do grupo, mas não listagem nem atualização estrutural. O `PUT /api/transactions/{id}` rejeita `installment` no body — correto para edição de ocorrência avulsa, insuficiente para o fluxo “editar o parcelamento”.

O frontend (Meu mês) precisa: (1) listar todas as parcelas do grupo ao abrir a edição; (2) avisar o impacto se valor ou quantidade mudarem; (3) persistir a mudança no **grupo inteiro** (valor novo em todas as parcelas; quantidade cria/remove no fim da série).

## Goals / Non-Goals

**Goals:**

- Endpoint de leitura das parcelas de um grupo `PARCELAMENTO` no escopo do usuário.
- Endpoint de atualização do grupo que aplica valor/quantidade/primeiro vencimento (e campos comuns) com regras previsíveis.
- Resposta rica o bastante para o front montar a lista e o aviso de impacto sem dry-run no servidor.
- Isolamento por usuário (mesmo padrão dos demais endpoints de grupo).

**Non-Goals:**

- Escopo “só esta parcela” para valor/quantidade (produto escolheu impacto no grupo todo).
- Edição estrutural de séries `RECORRENCIA` neste change.
- Preview/dry-run dedicado no backend (o front calcula impacto a partir do GET + formulário).
- Alterar o contrato do `PUT /{id}` para aceitar `installment`.

## Decisions

### 1. Dois endpoints no recurso de grupo já existente

- `GET /api/transactions/groups/{groupId}/installments` → `List<TransactionResponse>` ordenada por `installmentNumber` asc.
- `PUT /api/transactions/groups/{groupId}/installments` → body dedicado (não reutilizar `TransactionUpsertRequest` com `installment` aninhado no create).

**Alternativa considerada:** reutilizar `PUT /{id}` com flag de escopo. Rejeitada: mistura semântica de ocorrência vs grupo e conflita com a rejeição atual de `installment` no update.

### 2. Request de update do grupo

Campos:

- `installmentCount` (≥ 2)
- `installmentAmount` (> 0)
- `firstDueDate`
- `description` (aplicada a todas as parcelas)
- `tags` (substitui tags de todas as parcelas, mesmo padrão de replace do update avulso)
- `type` fixo implícito: apenas grupos `PARCELAMENTO` / `DESPESA` (como na criação)

`transactionDate` da criação original: preservar a da primeira parcela (ou a mais antiga); novas parcelas herdam o mesmo offset relativo à criação atual (`transactionDate` = `dueDate` da parcela, alinhado ao create atual que usa a mesma data base).

### 3. Semântica de impacto

| Mudança | Comportamento |
|--------|----------------|
| Valor da parcela | Atualiza `amount` de **todas** as parcelas do grupo (incluindo liquidadas) |
| Quantidade ↑ | Cria parcelas novas no fim (`installmentNumber` sequencial; `dueDate = firstDueDate + (n-1) months`) |
| Quantidade ↓ | Remove apenas parcelas do **fim** da série que **não** estejam liquidadas (`PAGO` / `PAGO_COM_ATRASO`). Se for necessário remover uma liquidada para atingir o novo count → `400` |
| `firstDueDate` | Recalcula `dueDate` de todas as parcelas como `firstDueDate + (number-1) months` e recalcula status das não liquidadas |
| Descrição / tags | Propagam para todas as parcelas |

Após qualquer mudança, atualizar `installmentCount` em todas as parcelas remanescentes e recalcular status via `TransactionStatusCalculator`.

### 4. Resposta do PUT

Retornar a lista atualizada de parcelas (mesmo shape do GET), para o front invalidar o extract e atualizar a UI sem um GET extra obrigatório.

### 5. Validação de grupo

- `groupId` inexistente ou de outro usuário → 404
- Grupo não é `PARCELAMENTO` → 400
- Payload inválido → 400 com mensagem clara

## Risks / Trade-offs

- [Alterar valor de parcela já paga distorce histórico] → Mitigação: produto pediu impacto em todas; front DEVE exibir aviso explícito antes do PUT. Futuro: preferência “não alterar liquidadas” se necessário.
- [Reduzir quantidade com liquidadas no meio/fim] → Mitigação: só remove do fim e só não liquidadas; senão rejeita.
- [Anexos em parcelas removidas] → Mitigação: cascade de delete de anexos/tags como no `deleteInstallmentGroup` / delete individual.
- [Concorrência de dois edits] → Aceitável: last-write-wins; sem locking otimista neste change.

## Migration Plan

- Deploy apenas aditivo (novos endpoints).
- Rollback: remover endpoints; dados permanecem consistentes.
- Front pode shipar depois, usando GET/PUT novos.

## Open Questions

- _(nenhuma bloqueante — impacto em liquidadas e remoção só do fim foram decididos aqui; revisar com produto se o aviso de UI for insuficiente)_
