package com.meudindin.api.sdui;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ComponentCatalogService {

    private final SduiComponentCatalog catalog;
    private final SduiCompositionValidator compositionValidator;

    public ComponentCatalogService(SduiComponentCatalog catalog, SduiCompositionValidator compositionValidator) {
        this.catalog = catalog;
        this.compositionValidator = compositionValidator;
    }

    public List<SduiComponent> normalizeForClient(String appVersion, String cohort, List<SduiComponent> components) {
        return compositionValidator.normalizeAndValidate(appVersion, components);
    }

    public void validateComposition(String appVersion, List<SduiComponent> components) {
        compositionValidator.validateDeliverable(appVersion, components);
    }

    public List<String> supportedComponentKeys(String appVersion) {
        return catalog.supportedComponentKeys(appVersion);
    }
}
