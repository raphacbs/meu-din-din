package com.meudindin.api.sdui;

import org.springframework.stereotype.Service;

@Service
public class RolloutService {

    private final AppSduiProperties properties;

    public RolloutService(AppSduiProperties properties) {
        this.properties = properties;
    }

    public boolean canReceiveNewComponents(String cohort) {
        if (!properties.getRollout().isEnabled()) {
            return false;
        }
        if (cohort == null || cohort.isBlank()) {
            return false;
        }
        return properties.getRollout().getBetaCohorts().stream()
                .anyMatch(betaCohort -> betaCohort.equalsIgnoreCase(cohort));
    }
}
