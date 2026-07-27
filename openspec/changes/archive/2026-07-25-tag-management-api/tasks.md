## 1. Domínio e repositório

- [x] 1.1 Adicionar query agregada em `TransactionTagRepository` (tags distintas + usageCount por userId)
- [x] 1.2 Adicionar métodos de busca/delete por userId + tag normalizada

## 2. Serviço e API

- [x] 2.1 Implementar `TagService` com normalização, list, rename (merge) e delete
- [x] 2.2 Criar DTOs e `TagController` (`GET /api/tags`, `PUT /api/tags/rename`, `DELETE /api/tags/{tagName}`)
- [x] 2.3 Registrar rotas na configuração de segurança (autenticadas, CSRF em mutações web)

## 3. Testes

- [x] 3.1 Teste de integração: listar tags com contagem
- [x] 3.2 Teste de integração: renomear tag e merge quando destino já existe
- [x] 3.3 Teste de integração: excluir tag e isolamento entre usuários
