package com.meudindin.api.sdui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.meudindin.api.common.ValidationException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SduiCompositionValidatorTest {

    private final SduiCompositionValidator validator = new SduiCompositionValidator(new SduiComponentCatalog());

    @Test
    void resolvesUnsupportedComponentToFallback() {
        SduiComponent component = new SduiComponent(
                "insight-card",
                "1",
                Map.of("message", "Resumo"),
                new SduiComponent("statement-summary", "1", Map.of("summaryOnly", true), null)
        );

        List<SduiComponent> resolved = validator.normalizeAndValidate("1.0.0", List.of(component));

        assertThat(resolved).hasSize(1);
        assertThat(resolved.get(0).type()).isEqualTo("statement-summary");
        assertThat(resolved.get(0).version()).isEqualTo("1");
        assertThat(resolved.get(0).fallback()).isNull();
    }

    @Test
    void keepsSupportedComponentWithoutFallbackPayload() {
        SduiComponent component = new SduiComponent(
                "transaction-list",
                "1",
                Map.of("items", List.of()),
                null
        );

        List<SduiComponent> resolved = validator.normalizeAndValidate("1.0.0", List.of(component));

        assertThat(resolved.get(0).type()).isEqualTo("transaction-list");
        assertThat(resolved.get(0).fallback()).isNull();
    }

    @Test
    void rejectsCompositionWithoutCompatibleFallback() {
        SduiComponent component = new SduiComponent(
                "unknown-widget",
                "1",
                Map.of("value", 1),
                null
        );

        assertThatThrownBy(() -> validator.normalizeAndValidate("1.0.0", List.of(component)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("No compatible fallback");
    }
}
