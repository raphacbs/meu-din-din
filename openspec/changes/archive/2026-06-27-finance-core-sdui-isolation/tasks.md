## 1. Fundacao de dominio e persistencia

- [x] 1.1 Modelar entidades e migracoes Flyway para transacoes, recorrencia e metadados de anexos.
- [x] 1.2 Implementar repositories com filtro obrigatorio por usuario/tenant em todas as consultas.
- [x] 1.3 Criar validacoes de negocio para tipos DESPESA/RECEITA e campos obrigatorios.

## 2. API de transacoes e isolamento

- [x] 2.1 Implementar servicos e controllers de CRUD de transacoes com confirmacao de pagamento.
- [x] 2.2 Expor operacoes de anexos de transacao com validacao de ownership.
- [x] 2.3 Garantir respostas de acesso fora de escopo sem vazamento de metadados sensiveis.

## 3. Projecao de saldo com latencia de minutos

- [x] 3.1 Implementar job periodico (5-15 min) para consolidacao de projecoes por usuario.
- [x] 3.2 Expor endpoint de projecao com `meta.generatedAt` para indicar frescor dos dados.
- [x] 3.3 Criar testes de consistencia para projecao entre usuarios distintos.

## 4. Contrato SDUI e compatibilida/de

- [x] 4.1 Padronizar envelope `{ data, meta, links }` em endpoints SDUI de listagem, extrato e projecao.
- [x] 4.2 Definir estrutura de componente com `type`, `version`, `props` e estrategia de fallback.
- [x] 4.3 Implementar regra de rollout progressivo por coorte/versao de cliente.
- [x] 4.4 Definir catalogo de componentes suportados pelo renderer mobile e matriz de compatibilidade por versao.
- [x] 4.5 Validar composicoes SDUI no backend para permitir novas telas sem deploy do app quando usarem apenas componentes suportados.

## 5. Seguranca e qualidade

- [x] 5.1 Configurar fluxo JWT em cookie HTTP-only com politicas de CORS/CSRF adequadas ao mobile.
- [x] 5.2 Reforcar isolamento com politicas/constraints no banco e migracoes correspondentes.
- [x] 5.3 Cobrir requisitos com testes de contrato SDUI, testes de isolamento e testes de regressao do dominio.