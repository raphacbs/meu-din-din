# dashboard-analytics

## Purpose

Endpoint autenticado de agregação anual/mensal para gráficos do dashboard (totais mensais, radar de tags, Pareto).

## Requirements

### Requirement: API provides yearly dashboard analytics
The system SHALL expose an authenticated endpoint that returns aggregated dashboard analytics for a calendar year for the current user.

#### Scenario: Fetch dashboard analytics for a year
- **WHEN** an authenticated client requests `GET /api/analytics/dashboard?year={yyyy}` with a valid year
- **THEN** the API returns `200` with an envelope whose `data` includes `year`, `availableYears`, `monthlyTotals`, `tagRadar`, and `expensePareto`
- **AND** canceled transactions (`CANCELADA`) are excluded from all aggregates
- **AND** the effective date for year/month bucketing is `coalesce(dueDate, transactionDate)`
- **AND** only transactions belonging to the authenticated user are included

#### Scenario: Analytics request without authentication
- **WHEN** an unauthenticated client requests the dashboard analytics endpoint
- **THEN** the API rejects the request with an authentication error consistent with other finance endpoints

#### Scenario: Year with no transactions
- **WHEN** the authenticated user requests a year that has no non-canceled transactions
- **THEN** the API still returns `200` with twelve monthly entries whose expense and income totals are zero
- **AND** `availableYears` lists years that do have data for that user (possibly empty)

#### Scenario: Invalid year parameter
- **WHEN** the client omits `year` or sends a non-integer / out-of-range year
- **THEN** the API returns a client error (`400`) without aggregating data

### Requirement: Monthly totals cover income and expense per month
The analytics response SHALL include twelve months of expense and income totals for the requested year.

#### Scenario: Monthly totals shape
- **WHEN** dashboard analytics are returned for a year
- **THEN** `monthlyTotals` contains exactly twelve items with `month` from 1 to 12
- **AND** each item includes `expenseTotal` and `incomeTotal` as non-negative numbers derived from `DESPESA` and `RECEITA` respectively

### Requirement: Tag radar aggregates year and month expense totals
The analytics response SHALL include tag expense totals for the year and for each month of the year.

#### Scenario: Tag radar payload
- **WHEN** dashboard analytics are returned
- **THEN** `tagRadar.yearTotals` lists tags with annual expense amounts (transactions without tags omitted)
- **AND** `tagRadar.monthly` lists months 1–12 each with per-tag expense amounts for that month
- **AND** a transaction with multiple tags contributes its full amount to each associated tag

### Requirement: Expense Pareto series by tag
The analytics response SHALL include a Pareto-ready series of tagged expenses for the year.

#### Scenario: Pareto ordering and cumulative percent
- **WHEN** there are tagged expenses in the year
- **THEN** `expensePareto` is ordered by `amount` descending
- **AND** each item includes `tag`, `amount`, `percent`, and `cumulativePercent`
- **AND** percentages are relative to the sum of tagged expense amounts in that series

#### Scenario: No tagged expenses
- **WHEN** the year has no tagged expenses
- **THEN** `expensePareto` is an empty list
