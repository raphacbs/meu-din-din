## Context

Hoje o backend só cria transações unitárias via `POST /api/transactions` (`TransactionUpsertRequest`). Não há upload multipart, parser de PDF nem criação em lote. Anexos existentes são metadados JSON (URL/data URL), não blobs. O domínio não tem entidade de banco/conta — tags e `userId` isolam os dados. A change `alerts-and-pdf-followup` gera PDF de saída e não se relaciona a este fluxo.

O frontend (change separada) enviará o PDF + banco, revisará os itens e chamará o batch create com as linhas selecionadas.

### Fixture e layout da fatura Inter

Modelo de referência: `src/main/resources/modelo-fatura-inter.pdf` (neste exemplar, lançamentos nas páginas 3–6). **O número de páginas e a posição do extrato variam entre faturas** — o range 3–6 é só exemplo para aprender o padrão textual, **não** regra fixa do parser.

O parser MUST localizar lançamentos por **conteúdo/seção**, não por índice de página hardcoded:

| Seção (conteúdo) | Parser |
|------------------|--------|
| Resumo / **Data de Vencimento** / limites / ofertas de parcelamento | Metadados (ex.: vencimento → `dueDate` sugerido). **Não** extrair como lançamentos. |
| **Despesas da fatura** + blocos `CARTÃO …` com linhas `Data / Beneficiário / Valor` | **Única fonte de lançamentos** nesta v1 (onde quer que apareça no PDF). |
| **Próxima fatura**, encargos, boleto, texto legal | **Ignorar**. |

Padrão textual das linhas (do modelo):

- Cabeçalho repetido: titular, cartão mascarado, vencimento `dd/MM/yyyy`, total — **ignorar** como lançamento.
- Blocos `CARTÃO 5554****XXXX` com colunas `Data Movimentação | Beneficiário | Valor`.
- Linha (exemplo): `22 de mai. 2026 99Food *99Food - R$ 38,22`
  - Data em português abreviado (`mai.`, `jun.`, `set.`, …)
  - Beneficiário (pode incluir `(Parcela N de M)`)
  - Valor com sinal: `- R$` = despesa; `+ R$` = crédito/pagamento (ex.: `PAGAMENTO ON LINE`)
- Rodapé: `Total CARTÃO … R$ …` — **não** é lançamento.

Pode haver **vários cartões** na mesma fatura; concatenar lançamentos de todos os blocos dentro de **Despesas da fatura**.

## Goals / Non-Goals

**Goals:**

- Aceitar PDF da fatura + enum/código de banco (`INTER` na v1) e devolver lançamentos normalizados para revisão no cliente.
- Persistir em lote apenas os itens enviados no body do batch (seleção fica no frontend), reutilizando as mesmas regras de create avulsa (`DESPESA`, `dueDate` obrigatório, tags free-form).
- Isolar parsers por banco atrás de uma interface, para evoluir para detecção automática/IA sem quebrar o contrato.

**Non-Goals:**

- IA para identificar banco ou extrair lançamentos (futuro).
- Outros bancos além do Inter nesta entrega.
- Mapear itens da fatura para parcelamento/recorrência (cada linha vira DESPESA avulsa).
- Armazenar o PDF no servidor após o parse.
- Alterar contrato do create unitário existente.

## Decisions

### 1. Dois endpoints: parse e batch create

- **Decisão:**
  - `POST /api/transactions/import/parse` — `multipart/form-data`: `file` (PDF) + `bank` (ex.: `INTER`) → lista de lançamentos detectados.
  - `POST /api/transactions/import/batch` — JSON: lista de itens no formato compatível com upsert avulso → cria N transações no escopo do usuário.
- **Por quê:** Separar I/O pesado (PDF) da persistência; permite o usuário editar/selecionar no cliente sem reenviar o arquivo.
- **Alternativas:** endpoint único parse+save (sem revisão) — rejeitado; job assíncrono — overkill para faturas típicas.

### 2. Resposta do parse alinhada ao formulário de revisão

- **Decisão:** Cada item detectado inclui pelo menos: `description`, `amount`, `transactionDate`, `dueDate` (sugerido; se a fatura não trouxer vencimento por linha, usar data de vencimento da fatura ou da compra como fallback documentado), `type` fixo `DESPESA`, `tags` (lista, tipicamente vazia na v1), e um `sourceIndex` estável para rastreio na UI.
- **Por quê:** O frontend edita esses campos antes do batch; evita mapeamento ad hoc.
- **Alternativas:** devolver só texto bruto — empurra parsing para o cliente.

### 3. Parser pluggable por banco (Inter: detectar seção, não página fixa)

- **Decisão:** Interface `InvoicePdfParser` + implementação `InterInvoicePdfParser`; factory escolhe pelo `bank`. Biblioteca Apache PDFBox para extrair texto página a página.
- **Escopo (v1):** varrer o PDF e extrair lançamentos **apenas dentro da seção `Despesas da fatura`** (início no título da seção; fim ao encontrar seções como `Próxima fatura`, limites detalhados, encargos, etc., ou fim do documento). **Não** assumir páginas 3–6 — isso vale só para o PDF modelo de exemplo.
- **Metadados:** obter **Data de Vencimento** do resumo/cabeçalho onde aparecer.
- **Mapeamento de linha:**
  - `transactionDate` ← data da movimentação
  - `description` ← beneficiário (manter sufixo de parcela se houver)
  - `amount` ← valor absoluto em decimal
  - `type`/`entryKind` ← débito (`- R$`) vs crédito (`+ R$`); créditos no preview para o usuário desmarcar — no batch só o que o front enviar
  - `dueDate` ← vencimento da fatura, aplicado aos débitos
- **Por quê:** Faturas Inter mudam de tamanho; o padrão estável é o texto da seção e o formato da linha, não o índice da página.
- **Alternativas:** hardcode de páginas do exemplar — frágil; OCR — fora do escopo.
- **Fixture de teste:** `modelo-fatura-inter.pdf` valida o padrão de linha/seção; testes unitários de regex/estado também com trechos sintéticos em outras “posições”.

### 4. Batch create reutiliza `TransactionService.create`

- **Decisão:** Para cada item válido, chamar a mesma lógica de create avulsa (validação + persistTags + status). Resposta agregada: lista de criadas + erros por índice (falha parcial permitida ou all-or-nothing — ver Open Questions; default proposto: **transacional all-or-nothing** se o volume for pequeno, ou **best-effort com relatório** se preferirmos UX de “salvar o que deu”).
- **Preferência inicial:** best-effort com relatório `{ created: [...], failures: [{ index, message }] }` para não perder o lote inteiro por um item inválido após revisão.
- **Por quê:** Evita divergência de regras; espelha o create unitário.
- **Alternativas:** SQL bulk insert — perde validações e status calculado.

### 5. Segurança e limites de arquivo

- **Decisão:** Mesma auth JWT cookie + CSRF dos demais POSTs; validar `Content-Type`/extensão PDF; tamanho máximo configurável (ex.: 5–10 MB); rejeitar `bank` desconhecido com 400; não persistir o arquivo em disco além do processamento em memória/temp efêmero.
- **Por quê:** Primeiro multipart do projeto; limites evitam abuso.
- **Alternativas:** storage S3 do PDF — fora do escopo.

### 6. Datas e tipo na importação

- **Decisão:** Itens importados são sempre `DESPESA` avulsa. `dueDate` MUST estar presente no batch (obrigatório como no create de despesa). `paymentDate` opcional (null por padrão — deixa status a vencer/pendente conforme regras atuais).
- **Por quê:** Fatura de cartão = despesas; pagamento da fatura é outro evento.

## Risks / Trade-offs

- **[Risco]** Layout do PDF Inter muda e o parser quebra → **Mitigação:** testes com fixtures de PDF reais (anonimizados); mensagem de erro clara “não foi possível ler a fatura”; interface pronta para IA no futuro.
- **[Risco]** Extração ambígua (parcelas, estornos, IOF) → **Mitigação:** devolver linhas candidatas; usuário desmarca no frontend; documentar o que o parser inclui/exclui.
- **[Risco]** Multipart + CSRF no browser → **Mitigação:** documentar header `X-XSRF-TOKEN`; frontend usa FormData sem forçar Content-Type JSON.
- **[Risco]** Lote grande (centenas de linhas) → **Mitigação:** limite de itens no batch (ex.: 500); best-effort com relatório.
- **[Risco]** Confusão com PDF outbound (`alerts-and-pdf-followup`) → **Mitigação:** pacotes/nomes `import` / `invoice` distintos.

## Migration Plan

- Deploy backend independente; endpoints novos (não breaking).
- Frontend só ativa o fluxo quando a API estiver disponível.
- Rollback: desligar endpoints / reverter PR; nenhum dado de migração.

## Open Questions

- ~~Vencimento por linha?~~ **Resolvido pelo modelo:** não há vencimento por lançamento; usar **Data de Vencimento da fatura** como `dueDate` sugerido (front ainda edita em massa).
- ~~Páginas 3–6?~~ **Só exemplo** do `modelo-fatura-inter.pdf`; parser detecta pela seção **Despesas da fatura**.
- Como tratar linhas `+ R$` (pagamentos/antecipações) no preview: incluir desmarcadas por padrão vs omitir — **preferência:** incluir desmarcadas para transparência.
- Best-effort vs all-or-nothing no batch — default deste design: best-effort com relatório.
- Limite exato de tamanho do PDF e de itens (sugerido 10 MB / 500 itens) a calibrar na implementação.
