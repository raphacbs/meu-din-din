package com.meudindin.api.sdui;

import com.meudindin.api.common.EnvelopeResponse;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SduiEnvelopeSupport {

    public static final String SCHEMA_VERSION = "1";
    public static final String CATALOG_PATH = "/api/sdui/catalog";

    private SduiEnvelopeSupport() {
    }

    public static EnvelopeResponse<SduiScreen> forScreen(
            SduiScreen screen,
            String selfPath,
            Map<String, Object> extraMeta
    ) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("schemaVersion", SCHEMA_VERSION);
        if (extraMeta != null) {
            meta.putAll(extraMeta);
        }
        return EnvelopeResponse.of(
                screen,
                Map.copyOf(meta),
                Map.of(
                        "self", selfPath,
                        "catalog", CATALOG_PATH
                )
        );
    }
}
