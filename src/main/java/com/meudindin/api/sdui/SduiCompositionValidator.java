package com.meudindin.api.sdui;

import com.meudindin.api.common.ValidationException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SduiCompositionValidator {

    private final SduiComponentCatalog catalog;

    public SduiCompositionValidator(SduiComponentCatalog catalog) {
        this.catalog = catalog;
    }

    public List<SduiComponent> normalizeAndValidate(String appVersion, List<SduiComponent> components) {
        List<SduiComponent> resolved = components.stream()
                .map(component -> resolveForClient(appVersion, component))
                .toList();
        validateDeliverable(appVersion, resolved);
        return resolved;
    }

    public void validateDeliverable(String appVersion, List<SduiComponent> components) {
        for (SduiComponent component : components) {
            if (!catalog.isSupported(appVersion, component.type(), component.version())) {
                throw new ValidationException(
                        "Component not supported for client version: " + componentKey(component)
                );
            }
            if (component.fallback() != null) {
                throw new ValidationException("Deliverable SDUI components must not include fallback payloads");
            }
        }
    }

    private SduiComponent resolveForClient(String appVersion, SduiComponent component) {
        if (catalog.isSupported(appVersion, component.type(), component.version())) {
            return withoutFallback(component);
        }
        if (component.fallback() != null) {
            return resolveForClient(appVersion, component.fallback());
        }
        throw new ValidationException("No compatible fallback for component: " + componentKey(component));
    }

    private SduiComponent withoutFallback(SduiComponent component) {
        return new SduiComponent(component.type(), component.version(), component.props(), null);
    }

    private String componentKey(SduiComponent component) {
        return component.type() + "@" + component.version();
    }
}
