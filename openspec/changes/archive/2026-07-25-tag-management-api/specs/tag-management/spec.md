# tag-management

## Purpose

Gestão de tags do usuário autenticado: listagem com contagem de uso, renomeação em massa e exclusão em massa, com isolamento por tenant.

## Requirements

### Requirement: Listar tags distintas do usuário
O sistema MUST expor `GET /api/tags` autenticado retornando tags distintas do usuário com contagem de transações associadas, ordenadas alfabeticamente por nome.

#### Scenario: Usuário com tags
- **WHEN** o usuário autenticado possui tags em transações
- **THEN** o sistema retorna HTTP 200 com lista de objetos contendo `name` e `usageCount`
- **AND** a lista está ordenada por `name` ascendente

#### Scenario: Usuário sem tags
- **WHEN** o usuário autenticado não possui tags
- **THEN** o sistema retorna HTTP 200 com lista vazia

#### Scenario: Não autenticado
- **WHEN** um cliente sem sessão válida chama `GET /api/tags`
- **THEN** o sistema rejeita com HTTP 401/403 conforme padrão de segurança

### Requirement: Renomear tag em massa
O sistema MUST expor `PUT /api/tags/rename` autenticado aceitando `from` e `to`, normalizando ambos (trim, não vazio, máx. 128 caracteres), e MUST atualizar todas as ocorrências da tag `from` do usuário para `to`.

#### Scenario: Renomeação simples
- **WHEN** o usuário autenticado envia `{ "from": "mercado", "to": "Mercado" }` e possui vínculos com `mercado`
- **THEN** todos os vínculos passam a usar `Mercado`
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
O sistema MUST expor `DELETE /api/tags/{tagName}` autenticado removendo todos os vínculos da tag normalizada do usuário.

#### Scenario: Exclusão bem-sucedida
- **WHEN** o usuário autenticado exclui uma tag existente
- **THEN** todos os vínculos dessa tag são removidos
- **AND** o sistema retorna HTTP 204

#### Scenario: Tag inexistente
- **WHEN** a tag não existe para o usuário
- **THEN** o sistema retorna HTTP 204 (idempotente)

### Requirement: Isolamento por usuário
O sistema MUST restringir list/rename/delete ao `userId` autenticado; tags de outros usuários MUST NOT ser afetadas.

#### Scenario: Isolamento entre tenants
- **WHEN** dois usuários possuem a mesma string de tag
- **THEN** renomear ou excluir por um usuário não altera tags do outro
