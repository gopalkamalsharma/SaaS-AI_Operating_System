package com.saas.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.Executor;


@SpringBootApplication
@EnableAsync // Enables asynchronous thread management inside the application container
public class BackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }

    @Bean(name = "cognitiveTaskExecutor")
    public Executor cognitiveTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);      // Base threads dedicated to running local LLM calls
        executor.setMaxPoolSize(10);     // Max threads allowed to spawn under sudden webhook spikes
        executor.setQueueCapacity(500);  // Backlog buffer for tasks before throttling
        executor.setThreadNamePrefix("AI-Worker-");
        executor.initialize();
        return executor;
    }
}
