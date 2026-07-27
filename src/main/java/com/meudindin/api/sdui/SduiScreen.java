package com.meudindin.api.sdui;

import java.util.List;

public record SduiScreen(String screenId, List<SduiComponent> components) {
}
