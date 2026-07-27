package com.meudindin.api.sdui;

import com.meudindin.api.common.EnvelopeResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sdui")
public class SduiCatalogController {

    private final SduiComponentCatalog catalog;

    public SduiCatalogController(SduiComponentCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/catalog")
    public EnvelopeResponse<Map<String, Object>> catalog(
            @RequestHeader(value = "X-App-Version", required = false) String appVersion
    ) {
        String resolvedVersion = appVersion == null || appVersion.isBlank() ? "1.0.0" : appVersion;
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("supportedComponents", catalog.supportedComponentKeys(resolvedVersion));
        data.put("compatibilityMatrix", catalog.compatibilityMatrix());
        data.put("componentStructure", Map.of(
                "type", "string",
                "version", "string",
                "props", "object",
                "fallback", "component|null"
        ));

        return EnvelopeResponse.of(
                data,
                Map.of(
                        "schemaVersion", SduiEnvelopeSupport.SCHEMA_VERSION,
                        "appVersion", resolvedVersion
                ),
                Map.of("self", SduiEnvelopeSupport.CATALOG_PATH)
        );
    }
}
