package com.embl.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class AppConfig {

    @Bean
    @Primary
    RestClient.Builder restClientBuilder(AppProperties appProperties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(Math.min(2_000, appProperties.getSearch().getHttpTimeoutMs())))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(appProperties.getSearch().getHttpTimeoutMs()));
        return RestClient.builder().requestFactory(factory);
    }

    @Bean(name = "grantApiExecutor")
    ThreadPoolTaskExecutor grantApiExecutor(AppProperties appProperties) {
        AppProperties.EuropePmc.GrantApi.Executor grantExecutor = appProperties.getEuropePmc().getGrantApi().getExecutor();
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(grantExecutor.getPoolSize());
        executor.setMaxPoolSize(grantExecutor.getPoolSize());
        executor.setQueueCapacity(grantExecutor.getQueueCapacity());
        executor.setThreadNamePrefix("grant-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(grantExecutor.getAwaitTerminationSeconds());
        executor.initialize();
        return executor;
    }
}
