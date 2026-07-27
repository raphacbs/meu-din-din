## 1. Preferências do usuário

- [x] 1.1 Criar migration para persistir preferências (coluna tipada ou JSON) com default `blockPastMonthMutations = true`
- [x] 1.2 Criar DTO de request/response de preferências
- [x] 1.3 Implementar service + `GET`/`PUT /api/users/me/preferences` autenticados
- [x] 1.4 Testes de integração: default, update, isolamento por usuário
- [x] 1.5 Documentar endpoints (OpenAPI/Postman conforme padrão do repo)

## 2. Exclusão recorrente from-here

- [x] 2.1 Definir path final do endpoint (`DELETE .../recurrence/from-here` ou equivalente) e registrar no controller
- [x] 2.2 Implementar service: validar `RECORRENCIA`, calcular data efetiva, deletar alvo + futuras (tags/anexos)
- [x] 2.3 Ajustar regra de materialização (`nextOccurrenceDate` / horizonte / inativação) para não regenerar removidas
- [x] 2.4 Testes: exclusão parcial da série, rejeição de não-recorrente, isolamento, job não rematerializa
- [x] 2.5 Documentar endpoint

## 3. Desfazer liquidação (especificação explícita)

- [x] 3.1 Garantir/cobertura de teste de `PUT` com `paymentDate` nulo recalculando status pendente
- [x] 3.2 Confirmar que o contrato de update aceita `paymentDate` ausente/null sem rejeitar
