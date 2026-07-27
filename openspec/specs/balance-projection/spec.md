## Purpose

Projeção de saldo futuro com processamento periódico e leitura isolada por usuário.

## Requirements

### Requirement: Projecao de saldo com latencia de minutos
O sistema MUST disponibilizar projecao de saldo futuro com atualizacao periodica em janela de minutos, sem exigir recalculo completo a cada consulta.

#### Scenario: Consulta de projecao atualizada
- **WHEN** o usuario consulta a projecao apos a execucao do processamento periodico
- **THEN** o sistema retorna os valores projetados e informa o instante de geracao em `meta.generatedAt`

### Requirement: Processamento periodico de projecao
O sistema MUST executar processamento recorrente que consolida transacoes recorrentes e eventos confirmados para gerar a projecao.

#### Scenario: Janela de processamento
- **WHEN** a janela periodica de projecao e disparada
- **THEN** o sistema recalcula a projecao considerando dados elegiveis do usuario e substitui a visao anterior

### Requirement: Consistencia de leitura por usuario
O sistema MUST retornar projecao isolada por usuario, sem misturar eventos de outros tenants.

#### Scenario: Consulta entre usuarios distintos
- **WHEN** dois usuarios consultam projecao no mesmo periodo
- **THEN** cada usuario recebe apenas os dados derivados das proprias transacoes
