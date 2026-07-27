package com.meudindin.api.common;

import java.util.Map;

public record EnvelopeResponse<T>(T data, Map<String, Object> meta, Map<String, Object> links) {

    public static <T> EnvelopeResponse<T> of(T data) {
        return new EnvelopeResponse<>(data, Map.of(), Map.of());
    }

    public static <T> EnvelopeResponse<T> of(T data, Map<String, Object> meta, Map<String, Object> links) {
        return new EnvelopeResponse<>(data, meta, links);
    }
}
