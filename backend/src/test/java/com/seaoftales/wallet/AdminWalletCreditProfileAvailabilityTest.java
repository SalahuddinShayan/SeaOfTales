package com.seaoftales.wallet;

import com.seaoftales.wallet.controller.AdminWalletCreditController;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AdminWalletCreditProfileAvailabilityTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(ProfileAvailabilityConfiguration.class);

    @Test
    void endpointIsRegisteredWithoutExplicitActiveProfile() {
        runner.run(context -> assertThat(context).hasSingleBean(AdminWalletCreditController.class));
    }

    @Test
    void endpointIsRegisteredInProduction() {
        withProfiles("prod").run(context -> assertThat(context).hasSingleBean(AdminWalletCreditController.class));
    }

    @Test
    void endpointIsRegisteredWithDevelopmentAndProductionTogether() {
        withProfiles("dev", "prod").run(context -> assertThat(context).hasSingleBean(AdminWalletCreditController.class));
    }

    @Test
    void endpointIsRegisteredInDevelopment() {
        withProfiles("dev").run(context -> assertThat(context).hasSingleBean(AdminWalletCreditController.class));
    }

    private ApplicationContextRunner withProfiles(String... profiles) {
        return runner.withInitializer(context -> context.getEnvironment().setActiveProfiles(profiles));
    }

    @Configuration(proxyBeanMethods = false)
    @Import(AdminWalletCreditController.class)
    static class ProfileAvailabilityConfiguration {
        @Bean
        AdminWalletCreditService adminWalletCreditService() {
            return mock(AdminWalletCreditService.class);
        }
    }
}
