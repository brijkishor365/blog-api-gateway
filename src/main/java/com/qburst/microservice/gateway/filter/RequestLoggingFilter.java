package com.qburst.microservice.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    private static final Set<String> EXCLUDED_PATHS = Set.of(
            "/actuator",
            "/favicon.ico"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange,
                             GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();

        String path = request.getURI().getPath();

        if (EXCLUDED_PATHS.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange);
        }

        long start = System.nanoTime();

        String method = request.getMethod().name();

        String ip = Optional.ofNullable(request.getRemoteAddress())
                .map(addr -> addr.getAddress().getHostAddress())
                .orElse("unknown");

        String userAgent =
                Optional.ofNullable(request.getHeaders().getFirst("User-Agent"))
                        .orElse("unknown");

        String routeId =
                Optional.ofNullable(exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR))
                        .map(route -> ((Route) route).getId())
                        .orElse("unknown");

        return exchange.getPrincipal()

                .defaultIfEmpty(new AnonymousAuthenticationToken(
                        "gateway",
                        "anonymous",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))
                ))

                .cast(Authentication.class)

                .flatMap(authentication -> {

                    String user = authentication.getName();

                    log.info(
                            "Incoming Request | route={} method={} path={} user={} ip={} userAgent={}",
                            routeId,
                            method,
                            path,
                            user,
                            ip,
                            userAgent
                    );
                    log.info("traceId={}", MDC.get("traceId"));
                    log.info("spanId={}", MDC.get("spanId"));

                    return chain.filter(exchange)
                            .doFinally(signal -> {

                                long duration =
                                        TimeUnit.NANOSECONDS.toMillis(
                                                System.nanoTime() - start);

                                HttpStatusCode status =
                                        exchange.getResponse().getStatusCode();

                                log.info(
                                        "Completed Request | route={} status={} duration={}ms",
                                        routeId,
                                        status != null ? status.value() : 0,
                                        duration
                                );
                            });

                });

    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }

}
