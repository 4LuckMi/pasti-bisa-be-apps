package com.pasti_bisa.backend;

import org.junit.jupiter.api.Test;
import com.pasti_bisa.backend.shared.security.DeploymentSafetyValidator;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeploymentSafetyValidatorTests {
    @Test
    void rejectsDefaultSaltPaddedWithWhitespace() {
        var validator = new DeploymentSafetyValidator("staging",
                " local-development-only-change-me ", "rate-limit-salt-with-at-least-32-characters", false, false);

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("VISITOR_ANALYTICS_SALT");
    }

    @Test
    void rejectsReusingOneSaltForDifferentPurposes() {
        String shared = "shared-salt-with-at-least-32-characters";
        var validator = new DeploymentSafetyValidator("production", shared, shared, false, false);

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be different");
    }

    @Test
    void acceptsDistinctDeploymentSalts() {
        var validator = new DeploymentSafetyValidator("staging",
                "visitor-salt-with-at-least-32-characters",
                "rate-limit-salt-with-at-least-32-characters", false, false);

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }
}
