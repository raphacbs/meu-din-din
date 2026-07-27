package com.meudindin.api.finance.service;

import com.meudindin.api.common.ResourceNotFoundException;
import com.meudindin.api.finance.domain.UserEntity;
import com.meudindin.api.finance.repository.UserRepository;
import com.meudindin.api.finance.web.ProjectionResponse;
import com.meudindin.api.finance.web.TransactionResponse;
import com.meudindin.api.sdui.SduiCompositionValidator;
import com.meudindin.api.sdui.RolloutService;
import com.meudindin.api.sdui.SduiComponent;
import com.meudindin.api.sdui.SduiScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class FinanceSduiService {

    private final UserRepository userRepository;
    private final RolloutService rolloutService;
    private final SduiCompositionValidator compositionValidator;

    public FinanceSduiService(
            UserRepository userRepository,
            RolloutService rolloutService,
            SduiCompositionValidator compositionValidator
    ) {
        this.userRepository = userRepository;
        this.rolloutService = rolloutService;
        this.compositionValidator = compositionValidator;
    }

    public SduiScreen listing(Long userId, String appVersionHeader, String cohortHeader, List<TransactionResponse> data) {
        ClientContext context = resolveContext(userId, appVersionHeader, cohortHeader);
        List<SduiComponent> components = new ArrayList<>();
        components.add(new SduiComponent(
                "transaction-list",
                "1",
                Map.of("items", data),
                null
        ));
        maybeAddInsightCard(context, components, data.size());
        return buildScreen("transactions-listing", context, components);
    }

    public SduiScreen extract(Long userId, String appVersionHeader, String cohortHeader, List<TransactionResponse> data) {
        ClientContext context = resolveContext(userId, appVersionHeader, cohortHeader);
        List<SduiComponent> components = List.of(
                new SduiComponent(
                        "statement-summary",
                        "1",
                        Map.of("entries", data),
                        null
                )
        );
        return buildScreen("transactions-extract", context, components);
    }

    public SduiScreen projection(Long userId, String appVersionHeader, String cohortHeader, ProjectionResponse data) {
        ClientContext context = resolveContext(userId, appVersionHeader, cohortHeader);
        List<SduiComponent> components = List.of(
                new SduiComponent(
                        "projection-summary",
                        "1",
                        Map.of("projection", data),
                        null
                )
        );
        return buildScreen("balance-projection", context, components);
    }

    private void maybeAddInsightCard(ClientContext context, List<SduiComponent> components, int transactionCount) {
        SduiComponent betaComponent = new SduiComponent(
                "insight-card",
                "1",
                Map.of("message", "Resumo inteligente", "transactionCount", transactionCount),
                new SduiComponent(
                        "statement-summary",
                        "1",
                        Map.of("summaryOnly", true),
                        null
                )
        );
        if (rolloutService.canReceiveNewComponents(context.cohort())) {
            components.add(betaComponent);
        }
    }

    private SduiScreen buildScreen(String screenId, ClientContext context, List<SduiComponent> components) {
        List<SduiComponent> normalized = compositionValidator.normalizeAndValidate(context.appVersion(), components);
        return new SduiScreen(screenId, normalized);
    }

    private ClientContext resolveContext(Long userId, String appVersionHeader, String cohortHeader) {
        UserEntity user = userRepository.findById(userId).orElseThrow(ResourceNotFoundException::new);
        String appVersion = appVersionHeader == null || appVersionHeader.isBlank() ? user.getAppVersion() : appVersionHeader;
        String cohort = cohortHeader == null || cohortHeader.isBlank() ? user.getCohort() : cohortHeader;
        return new ClientContext(appVersion, cohort);
    }

    private record ClientContext(String appVersion, String cohort) {
    }
}
