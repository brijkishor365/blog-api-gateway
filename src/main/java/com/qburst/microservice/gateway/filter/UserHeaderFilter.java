package com.qburst.microservice.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

@Component
public class UserHeaderFilter implements GlobalFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        return exchange.getPrincipal()
                .filter(Authentication.class::isInstance)
                .cast(Authentication.class)
                .flatMap(auth -> {
                    Object principal = auth.getPrincipal();

                    if (!(principal instanceof Jwt jwt)) {
                        return chain.filter(exchange);
                    }

                    String userId = Optional.ofNullable(jwt.getSubject()).orElse("unknown");
                    List<String> roles = Optional.ofNullable(jwt.getClaimAsStringList("roles"))
                            .orElse(List.of());
                    String rolesHeader = String.join(",", roles);

                    ServerHttpRequest mutatedRequest =
                            exchange.getRequest()
                                    .mutate()
                                    .headers(headers -> {
                                        headers.remove("X-User-Id");
                                        headers.remove("X-User-Roles");

                                        headers.add("X-User-Id", userId);
                                        headers.add("X-User-Roles", rolesHeader);
                                    })
                                    .build();

                    return chain.filter(
                            exchange.mutate()
                                    .request(mutatedRequest)
                                    .build()
                    );
                })
                .switchIfEmpty(chain.filter(exchange));
    }
}
