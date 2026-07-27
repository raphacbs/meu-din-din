package com.meudindin.api.sdui;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class SduiComponentCatalog {

    private static final Map<String, List<ComponentDefinition>> SUPPORTED_BY_APP_VERSION = Map.of(
            "1.0.0", List.of(
                    def("transaction-list", "1"),
                    def("statement-summary", "1"),
                    def("projection-summary", "1")
            ),
            "1.1.0", List.of(
                    def("transaction-list", "1"),
                    def("statement-summary", "1"),
                    def("projection-summary", "1"),
                    def("insight-card", "1")
            )
    );

    public boolean isSupported(String appVersion, String type, String version) {
        return supportedFor(appVersion).contains(componentKey(type, version));
    }

    public List<String> supportedComponentKeys(String appVersion) {
        return supportedFor(appVersion);
    }

    public Map<String, List<String>> compatibilityMatrix() {
        Map<String, List<String>> matrix = new LinkedHashMap<>();
        SUPPORTED_BY_APP_VERSION.forEach((version, definitions) ->
                matrix.put(version, definitions.stream().map(ComponentDefinition::key).toList())
        );
        return matrix;
    }

    public List<ComponentDefinition> definitionsFor(String appVersion) {
        String resolvedVersion = resolveCatalogVersion(appVersion);
        return SUPPORTED_BY_APP_VERSION.getOrDefault(resolvedVersion, SUPPORTED_BY_APP_VERSION.get("1.0.0"));
    }

    private List<String> supportedFor(String appVersion) {
        return definitionsFor(appVersion).stream().map(ComponentDefinition::key).toList();
    }

    private String resolveCatalogVersion(String appVersion) {
        return SUPPORTED_BY_APP_VERSION.keySet().stream()
                .filter(version -> compareVersion(version, appVersion) <= 0)
                .max(Comparator.comparing(v -> v, this::compareVersion))
                .orElse("1.0.0");
    }

    private static ComponentDefinition def(String type, String version) {
        return new ComponentDefinition(type, version);
    }

    private String componentKey(String type, String version) {
        return type + "@" + version;
    }

    private int compareVersion(String v1, String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");
        int max = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < max; i++) {
            int n1 = i < parts1.length ? Integer.parseInt(parts1[i]) : 0;
            int n2 = i < parts2.length ? Integer.parseInt(parts2[i]) : 0;
            if (n1 != n2) {
                return Integer.compare(n1, n2);
            }
        }
        return 0;
    }

    public record ComponentDefinition(String type, String version) {

        public String key() {
            return type + "@" + version;
        }
    }
}
