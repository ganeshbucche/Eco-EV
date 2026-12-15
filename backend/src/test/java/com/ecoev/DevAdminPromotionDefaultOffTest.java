package com.ecoev;

import com.ecoev.config.DevAdminBootstrapConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class DevAdminPromotionDefaultOffTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void devAdminPromotionBeanIsDisabledByDefaultEvenInDevProfile() {
        assertThat(applicationContext.getBeansOfType(DevAdminBootstrapConfig.class)).isEmpty();
    }
}
