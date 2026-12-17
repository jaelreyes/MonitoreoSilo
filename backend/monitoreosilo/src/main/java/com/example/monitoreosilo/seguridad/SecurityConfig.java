package com.example.monitoreosilo.seguridad;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
@Configuration
@org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
public class SecurityConfig {
    @Bean
    public SecurityFilterChain seguridad(HttpSecurity http, FiltroToken filtro) throws Exception {
        return http
                // Bearer explícito: la API no usa cookies de autenticación.
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable()).formLogin(c -> c.disable())
                .httpBasic(c -> c.disable()).logout(c -> c.disable())
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro",
                                "/api/auth/recuperacion/solicitar", "/api/auth/recuperacion/confirmar").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/silos/**", "/api/alertas/**", "/api/granjas/**",
                                "/api/seguimientos/**", "/api/movimientos/**")
                                .hasAnyRole("OPERARIO", "SUPERVISOR", "JEFATURA")
                        .requestMatchers("/api/**").authenticated().anyRequest().denyAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> {
                            res.setStatus(401); res.setContentType("application/json;charset=UTF-8");
                            res.getWriter().write("{\"message\":\"Inicia sesión nuevamente para actualizar los datos.\"}");
                        })
                        .accessDeniedHandler((req, res, ex) -> {
                            res.setStatus(403); res.setContentType("application/json;charset=UTF-8");
                            res.getWriter().write("{\"message\":\"No tienes permiso para esta operación.\"}");
                        }))
                .addFilterBefore(filtro, UsernamePasswordAuthenticationFilter.class).build();
    }
    @Bean
    public FilterRegistrationBean<FiltroToken> registroFiltro(FiltroToken filtro) {
        var registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false); return registro;
    }
}
