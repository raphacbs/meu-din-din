package com.meudindin.api.sdui;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SduiComponent(
        String type,
        String version,
        Map<String, Object> props,
        SduiComponent fallback
) {
}
