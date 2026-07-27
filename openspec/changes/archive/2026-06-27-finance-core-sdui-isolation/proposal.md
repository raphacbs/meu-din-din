## Why

O projeto precisa consolidar um nucleo funcional de financas pessoais com contrato de API estavel para o app mobile. Definir isso agora reduz retrabalho entre backend e cliente, especialmente com SDUI versionado e isolamento forte por usuario.

## What Changes

- Criar a base de transacoes financeiras (despesa/receita) com CRUD, confirmacao de pagamento, recorrencia e anexos.
- Definir capacidade de projecao de saldo com latencia aceitavel de minutos, priorizando processamento periodico.
- Estabelecer contrato SDUI com envelope `{ data, meta, links }`, versionamento de componentes e rollout progressivo.
- Implementar isolamento de dados em duas camadas: regras obrigatorias na aplicacao e reforco por politicas/constraints no banco.
- Delimitar explicitamente que alertas (e-mail/push) e PDF ficarao fora desta change, para uma segunda change dedicada.

## Capabilities

### New Capabilities
- `transactions-core`: CRUD de transacoes (DESPESA/RECEITA), recorrencia, confirmacao de pagamento e anexos.
- `balance-projection`: calculo e exposicao de projecao de saldo com atualizacao periodica (latencia de minutos).
- `sdui-finance-views`: contrato SDUI versionado para listagem, extrato e projecao, com rollout progressivo.
- `tenant-data-isolation`: isolamento estrito por usuario/tenant em logica de aplicacao e camada de banco.

### Modified Capabilities
- Nenhuma.

## Impact

- Endpoints REST de transacoes, extrato e projecao.
- Camadas de dominio: controller, service, repository e regras de seguranca.
- Modelo de dados para recorrencia, anexos e projecoes periodicas.
- Contratos de resposta consumidos pelo app React Native/Expo.
- Configuracao de seguranca (JWT em cookie HTTP-only, escopo de acesso) e regras de persistencia para isolamento.
