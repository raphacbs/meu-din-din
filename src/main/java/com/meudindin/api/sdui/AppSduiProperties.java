package com.meudindin.api.sdui;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.sdui")
public class AppSduiProperties {

    private Rollout rollout = new Rollout();

    public Rollout getRollout() {
        return rollout;
    }

    public void setRollout(Rollout rollout) {
        this.rollout = rollout;
    }

    public static class Rollout {

        private boolean enabled = true;
        private List<String> betaCohorts = new ArrayList<>(List.of("beta", "internal"));

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public List<String> getBetaCohorts() {
            return betaCohorts;
        }

        public void setBetaCohorts(List<String> betaCohorts) {
            this.betaCohorts = betaCohorts;
        }
    }
}
