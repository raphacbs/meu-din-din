## Context

Tags vivem na tabela `transaction_tag` com `uk_transaction_tag (transaction_id, tag)`. Não há entidade de catálogo separada — gestão opera diretamente sobre os vínculos existentes, mantendo o modelo enxuto do produto.

## Goals / Non-Goals

**Goals:**
- API REST autenticada para listar, renomear e excluir tags.
- Renomeação com merge seguro quando destino já existe na mesma transação.
- Normalização idêntica ao create de transação.

**Non-Goals:**
- Cores, ícones ou hierarquia de categorias.
- Nova tabela `user_tag`.
- Endpoints de create isolado (tags continuam criadas ao salvar transações).

## Decisions

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/tags` | Lista `{ name, usageCount }[]` ordenada por `name` |
| PUT | `/api/tags/rename` | Body `{ from, to }` — renomeia em massa |
| DELETE | `/api/tags/{tagName}` | Remove tag de todas as transações |

`tagName` na URL usa encoding percent (espaços, acentos).

### Renomeação com merge

1. Buscar todos os `transaction_tag` do usuário onde `tag = from` (normalizado).
2. Para cada registro, se a transação já possui `to`, deletar o registro `from`; senão, atualizar `tag = to`.
3. Transação `@Transactional` para atomicidade.

### Exclusão

Deletar todos os `transaction_tag` do usuário com `tag` igual ao nome normalizado. Idempotente: tag inexistente → 204.

### Respostas

- List: `200` com envelope `{ data: TagSummary[] }`
- Rename: `200` com `{ data: { renamedCount, mergedCount } }`
- Delete: `204` sem body

Erros de validação (`from`/`to` vazio, iguais, >128 chars): `400`.

## Risks / Trade-offs

- **Case-sensitive**: "Mercado" e "mercado" são tags distintas — consistente com o comportamento atual; renomear resolve duplicatas manualmente.
- **Analytics cache**: frontend invalida queries após rename/delete; backend não recalcula analytics (leitura sob demanda).

## Migration Plan

Sem migração Flyway — apenas código novo. Rollback = remover endpoints.
