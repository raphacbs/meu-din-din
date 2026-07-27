## Why

Tags substituem categorias no Meu Din Din, mas hoje são strings livres gravadas apenas em `transaction_tag`, sem API dedicada. O frontend precisa carregar **todas** as transações para montar autocomplete, e não há como renomear ou remover uma tag em massa — duplicatas e variações ("mercado", "Mercado") degradam analytics e filtros.

## What Changes

- Novo endpoint `GET /api/tags` listando tags distintas do usuário com contagem de uso, ordenadas alfabeticamente.
- Novo endpoint `PUT /api/tags/rename` para renomear uma tag em todas as transações do usuário (merge quando o destino já existir na mesma transação).
- Novo endpoint `DELETE /api/tags/{tagName}` para remover uma tag de todas as transações do usuário.
- Regras de normalização alinhadas ao `TransactionService` (trim, não vazio, máx. 128 caracteres).
- Isolamento por `userId` em todas as operações.

## Capabilities

### New Capabilities

- `tag-management`: listagem, renomeação e exclusão em massa de tags do usuário autenticado.

### Modified Capabilities

<!-- nenhuma — transações continuam aceitando tags free-form no create/update -->

## Impact

- Novo pacote/controller `TagController` (ou em `finance/web`).
- `TagService` + queries em `TransactionTagRepository`.
- Testes de integração para list/rename/delete e isolamento entre usuários.
- Frontend companion: change `tag-management-ui` (repo `meu-din-din-front`).
