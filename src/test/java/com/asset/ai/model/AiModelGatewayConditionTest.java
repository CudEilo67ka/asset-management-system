package com.asset.ai.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.asset.config.AiProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

class AiModelGatewayConditionTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(GatewayConfiguration.class);

    @Test
    void should_loadOnlyDisabledGateway_when_providerIsMissing() {
        contextRunner.run(context -> {
            assertThat(context.getBeansOfType(AiModelGateway.class)).hasSize(1);
            assertThat(context.getBean(AiModelGateway.class)).isInstanceOf(DisabledAiModelGateway.class);
        });
    }

    @Test
    void should_loadOnlyFakeGateway_when_providerIsFake() {
        contextRunner.withPropertyValues("asset.ai.provider=fake").run(context -> {
            assertThat(context.getBeansOfType(AiModelGateway.class)).hasSize(1);
            assertThat(context.getBean(AiModelGateway.class)).isInstanceOf(FakeAiModelGateway.class);
        });
    }

    @Test
    void should_loadOnlyDeepSeekGateway_when_providerIsDeepSeek() {
        contextRunner.withPropertyValues("asset.ai.provider=deepseek").run(context -> {
            assertThat(context.getBeansOfType(AiModelGateway.class)).hasSize(1);
            assertThat(context.getBean(AiModelGateway.class)).isInstanceOf(DeepSeekAiModelGateway.class);
        });
    }

    @Configuration(proxyBeanMethods = false)
    @Import({DisabledAiModelGateway.class, FakeAiModelGateway.class, DeepSeekAiModelGateway.class})
    static class GatewayConfiguration {
        @Bean
        AiProperties aiProperties() {
            return new AiProperties();
        }
    }
}
