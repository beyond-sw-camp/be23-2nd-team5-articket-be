package com.beyond.ticketing.common.configs;

import com.beyond.ticketing.common.security.RestAuthenticationEntryPoint;
import com.beyond.ticketing.common.auth.JwtTokenFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtTokenFilter jwtTokenFilter;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    @Autowired
    public SecurityConfig(JwtTokenFilter jwtTokenFilter, RestAuthenticationEntryPoint restAuthenticationEntryPoint) {
        this.jwtTokenFilter = jwtTokenFilter;
        this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
    }
    // 403도 JSON으로 통일하려면 RestAccessDeniedHandler도 만들어서 주입받아 추가하면 됨.

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                // CORS
                .cors(c -> c.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)

                // 세션 미사용(Stateless)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // JWT 검증 필터(토큰 -> Authentication 세팅)
                .addFilterBefore(jwtTokenFilter, UsernamePasswordAuthenticationFilter.class)

                // 401(인증 실패) 처리: AuthenticationEntryPoint
                .exceptionHandling(ex -> ex.authenticationEntryPoint(restAuthenticationEntryPoint))

                // 인가 정책
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/health",
                                "/member/create",
                                "/member/doLogin",
                                "/member/refresh-at",
                                "/member/google/doLogin",
                                "/member/kakao/doLogin",
                                "/concerts", "/concerts/**",
                                "/schedule/**",
                                "/venues", "/venues/**",
                                "/performers", "/performers/**",
                                "/schedules/**",
                                "/promotions", "/promotions/**",
                                "/user-concerts/reviews/best",
                                "/user-concerts/*/stats", "/user-concerts/*/reviews",
                                "/recommendations/keywords",
                                "/recommendations/sections",
                                "/ws-seatHold/**"

                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // 프론트 도메인에 맞게 수정
        config.setAllowedOrigins(Arrays.asList(
                "http://localhost:3000",
                "https://www.articket.cloud"
        ));

        config.setAllowedMethods(Arrays.asList("*"));
        config.setAllowedHeaders(Arrays.asList("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
