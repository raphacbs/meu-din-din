package com.meudindin.api.finance.web;

import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.finance.service.AnalyticsService;
import com.meudindin.api.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics", description = "Dashboard analytics aggregations")
public class AnalyticsController {

    private final CurrentUserProvider currentUserProvider;
    private final AnalyticsService analyticsService;

    public AnalyticsController(CurrentUserProvider currentUserProvider, AnalyticsService analyticsService) {
        this.currentUserProvider = currentUserProvider;
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    @Operation(
            summary = "Yearly dashboard analytics",
            description = """
                    Returns monthly expense/income totals, tag radar aggregates, and expense Pareto \
                    for the requested calendar year. Effective date is coalesce(dueDate, transactionDate). \
                    Canceled transactions are excluded. Radar and Pareto include only tagged DESPESA; \
                    multi-tag transactions contribute the full amount to each tag."""
    )
    public EnvelopeResponse<DashboardAnalyticsResponse> dashboard(
            @Parameter(description = "Calendar year (2000-2100)", required = true, example = "2026")
            @RequestParam(name = "year") Integer year
    ) {
        Long userId = currentUserProvider.userId();
        DashboardAnalyticsResponse analytics = analyticsService.getDashboard(userId, year);
        return EnvelopeResponse.of(
                analytics,
                Map.of(),
                Map.of("self", "/api/analytics/dashboard?year=" + analytics.year())
        );
    }
}
