package com.ecoev;

import com.ecoev.config.DevAdminBootstrapConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles({"dev", "prod"})
@TestPropertySource(properties = {
        "app.dev.admin-promotion.enabled=true",
        "app.dev.admin-promotion.email=ganesh.test@example.com"
})
class DevAdminPromotionGuardTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void devAdminPromotionBeanIsNeverLoadedWhenProdProfileIsActive() {
        assertThat(applicationContext.getBeansOfType(DevAdminBootstrapConfig.class)).isEmpty();
    }
}
