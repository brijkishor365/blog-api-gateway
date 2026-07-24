package com.qburst.microservice.gateway.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TraceDebugConfig {

    @Bean
    ApplicationRunner traceRunner(
            io.micrometer.tracing.Tracer tracer,
            io.micrometer.observation.ObservationRegistry registry) {

        return args -> {

            System.out.println("======================================");
            System.out.println("Tracer = " + tracer.getClass().getName());
            System.out.println("Registry = " + registry.getClass().getName());
            System.out.println("Current Span = " + tracer.currentSpan());
            System.out.println("======================================");

        };
    }

}
