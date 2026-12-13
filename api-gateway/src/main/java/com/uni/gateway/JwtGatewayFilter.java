package com.uni.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.Duration;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;


@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {
    private final SecretKey key;
    private final WebClient users;

    public JwtGatewayFilter(@Value("${jwt.secret}") String secret, WebClient.Builder serviceClient) {
        users = serviceClient.baseUrl("http://user-service").build();
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();
        if (!path.startsWith("/api/") || isPublic(path, method)) {
            return chain.filter(exchange);
        }
        String header = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(exchange, "Authentication required");
        }
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(header.substring(7)).getPayload();
            if ("SERVICE".equals(c.get("role", String.class))) return reject(exchange, "Authentication required or token invalid");
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange, "Authentication required or token invalid");
        }
        // Verify the session against current account state before forwarding to any service.
        return users.get().uri("/api/users/me").header("Authorization", header)
                .exchangeToMono(response -> response.releaseBody().thenReturn(response.statusCode().value()))
                .timeout(Duration.ofSeconds(5))
                .onErrorReturn(503)
                .flatMap(status -> {
                    if (status == 200) return chain.filter(exchange);
                    if (status == 401 || status == 403 || status == 404) return reject(exchange, "Session expired");
                    return error(exchange, HttpStatus.SERVICE_UNAVAILABLE, "Account verification unavailable");
                });
    }

    private boolean isPublic(String path, HttpMethod method) {
        if (HttpMethod.OPTIONS.equals(method)) return true;
        if (HttpMethod.POST.equals(method) && List.of("/api/auth/login", "/api/auth/register").contains(path)) return true;
        return HttpMethod.GET.equals(method) && (path.equals("/api/majors") || path.matches("/api/majors/[^/]+"));
    }

    private Mono<Void> reject(ServerWebExchange exchange, String message) {
        return error(exchange, HttpStatus.UNAUTHORIZED, message);
    }

    private Mono<Void> error(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"status\":" + status.value() + ",\"message\":\"" + message + "\",\"errors\":{}}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buf = exchange.getResponse().bufferFactory().wrap(body);
        return exchange.getResponse().writeWith(Mono.just(buf));
    }

    @Override
    public int getOrder() { return -10; }
}
