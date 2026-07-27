# tag-management

## Purpose

Gestão de tags do usuário autenticado: listagem com contagem de uso e cor, catálogo persistente, renomeação em massa e exclusão em massa, com isolamento por tenant e normalização de nomes em maiúsculas.

## Requirements

### Requirement: Normalização de nomes de tag
O sistema MUST normalizar todos os nomes de tag (trim, não vazio, máx. 128 caracteres, **maiúsculas**) ao persistir em transações, catálogo, rename, upsert e delete.

#### Scenario: Persistência em transação
- **WHEN** o usuário cria ou atualiza uma transação com tags `["mercado", " Mercado "]`
- **THEN** o sistema persiste uma única tag `MERCADO`

#### Scenario: Operações de gestão
- **WHEN** o usuário envia `"mercado"` em upsert, rename ou delete
- **THEN** o sistema trata o nome como `MERCADO`

### Requirement: Listar tags distintas do usuário
O sistema MUST expor `GET /api/tags` autenticado retornando tags distintas do usuário com contagem de transações associadas e cor do catálogo (`color`, padrão `#64748B`), ordenadas alfabeticamente por nome.

#### Scenario: Usuário com tags
- **WHEN** o usuário autenticado possui tags em transações
- **THEN** o sistema retorna HTTP 200 com lista de objetos contendo `name`, `usageCount` e `color`
- **AND** a lista está ordenada por `name` ascendente

#### Scenario: Usuário sem tags
- **WHEN** o usuário autenticado não possui tags
- **THEN** o sistema retorna HTTP 200 com lista vazia

#### Scenario: Não autenticado
- **WHEN** um cliente sem sessão válida chama `GET /api/tags`
- **THEN** o sistema rejeita com HTTP 401/403 conforme padrão de segurança

### Requirement: Upsert de tag no catálogo
O sistema MUST expor `PUT /api/tags` autenticado aceitando `{ name, color }`, normalizando o nome e a cor hex (`#RRGGBB`), e MUST criar ou atualizar a entrada em `user_tag` do usuário.

#### Scenario: Criar cor para tag existente
- **WHEN** o usuário envia `{ "name": "mercado", "color": "#FF5733" }` e a tag existe em transações
- **THEN** o sistema retorna HTTP 200 com `name: "MERCADO"`, `color: "#FF5733"` e `usageCount` atual

#### Scenario: Atualizar cor existente
- **WHEN** o usuário envia nova cor para tag já catalogada
- **THEN** o sistema atualiza a cor no catálogo

#### Scenario: Cor inválida
- **WHEN** `color` não é hex válido
- **THEN** o sistema rejeita com HTTP 400

### Requirement: Renomear tag em massa
O sistema MUST expor `PUT /api/tags/rename` autenticado aceitando `from` e `to`, normalizando ambos, e MUST atualizar todas as ocorrências da tag `from` do usuário para `to`, incluindo entradas do catálogo `user_tag`.

#### Scenario: Renomeação simples
- **WHEN** o usuário autenticado envia `{ "from": "mercado", "to": "supermercado" }` e possui vínculos com `MERCADO`
- **THEN** todos os vínculos passam a usar `SUPERMERCADO`
- **AND** o sistema retorna contagem de registros renomeados

#### Scenario: Merge quando destino já existe na mesma transação
- **WHEN** uma transação possui tanto `from` quanto `to` após normalização
- **THEN** o sistema remove o vínculo `from` sem violar `uk_transaction_tag`
- **AND** mantém um único vínculo `to`

#### Scenario: Validação de nomes iguais ou inválidos
- **WHEN** `from` e `to` são iguais após normalização, ou algum nome é vazio/após trim, ou excede 128 caracteres
- **THEN** o sistema rejeita com HTTP 400

#### Scenario: Tag origem inexistente
- **WHEN** `from` não existe para o usuário
- **THEN** o sistema retorna HTTP 200 com contagens zeradas (operação idempotente)

### Requirement: Excluir tag em massa
O sistema MUST expor `DELETE /api/tags/{tagName}` autenticado removendo todos os vínculos da tag normalizada do usuário e a entrada correspondente no catálogo `user_tag`.

#### Scenario: Exclusão bem-sucedida
- **WHEN** o usuário autenticado exclui uma tag existente
- **THEN** todos os vínculos dessa tag são removidos
- **AND** o sistema retorna HTTP 204

#### Scenario: Tag inexistente
- **WHEN** a tag não existe para o usuário
- **THEN** o sistema retorna HTTP 204 (idempotente)

### Requirement: Isolamento por usuário
O sistema MUST restringir list/upsert/rename/delete ao `userId` autenticado; tags de outros usuários MUST NOT ser afetadas.

#### Scenario: Isolamento entre tenants
- **WHEN** dois usuários possuem a mesma string de tag
- **THEN** renomear ou excluir por um usuário não altera tags do outro
