package com.meudindin.api.finance.web;

import com.meudindin.api.common.EnvelopeResponse;
import com.meudindin.api.finance.service.FinanceSduiService;
import com.meudindin.api.finance.service.ProjectionService;
import com.meudindin.api.security.CurrentUserProvider;
import com.meudindin.api.sdui.SduiEnvelopeSupport;
import com.meudindin.api.sdui.SduiScreen;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projections")
public class ProjectionController {

    private final CurrentUserProvider currentUserProvider;
    private final ProjectionService projectionService;
    private final FinanceSduiService financeSduiService;

    public ProjectionController(
            CurrentUserProvider currentUserProvider,
            ProjectionService projectionService,
            FinanceSduiService financeSduiService
    ) {
        this.currentUserProvider = currentUserProvider;
        this.projectionService = projectionService;
        this.financeSduiService = financeSduiService;
    }

    @GetMapping("/current")
    public EnvelopeResponse<ProjectionResponse> current() {
        Long userId = currentUserProvider.userId();
        ProjectionResponse projection = projectionService.getCurrentForUser(userId);
        return EnvelopeResponse.of(
                projection,
                Map.of("generatedAt", projection.generatedAt()),
                Map.of("self", "/api/projections/current")
        );
    }

    @PostMapping("/recalculate")
    public EnvelopeResponse<ProjectionResponse> recalculate() {
        Long userId = currentUserProvider.userId();
        ProjectionResponse projection = projectionService.recalculateNow(userId);
        return EnvelopeResponse.of(
                projection,
                Map.of("generatedAt", projection.generatedAt()),
                Map.of("self", "/api/projections/recalculate")
        );
    }

    @GetMapping("/sdui")
    public EnvelopeResponse<SduiScreen> sduiProjection(
            @RequestHeader(value = "X-App-Version", required = false) String appVersion,
            @RequestHeader(value = "X-Client-Cohort", required = false) String cohort
    ) {
        Long userId = currentUserProvider.userId();
        ProjectionResponse projection = projectionService.getCurrentForUser(userId);
        SduiScreen screen = financeSduiService.projection(userId, appVersion, cohort, projection);
        return SduiEnvelopeSupport.forScreen(
                screen,
                "/api/projections/sdui",
                Map.of("generatedAt", projection.generatedAt())
        );
    }
}
