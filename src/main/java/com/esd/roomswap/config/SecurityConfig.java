package com.esd.roomswap.config;

import com.esd.roomswap.security.AppOidcUserService;
import com.esd.roomswap.security.CsrfCookieFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, AppOidcUserService oidcUserService) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/student/**").hasRole("STUDENT")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll())            // static front-end + OAuth endpoints
            .oauth2Login(oauth -> oauth
                .userInfoEndpoint(u -> u.oidcUserService(oidcUserService))
                .defaultSuccessUrl("/", true)
                .failureHandler((request, response, exception) -> {
                    String msg = "Login failed. Please try again.";
                    if (exception instanceof OAuth2AuthenticationException oae && oae.getError() != null) {
                        String code = oae.getError().getErrorCode();
                        if ("not_registered".equals(code)) {
                            msg = "This Google account is not registered in the system. Contact the hostel office.";
                        } else if ("unverified_email".equals(code)) {
                            msg = "Your Google account e-mail is not verified.";
                        }
                    }
                    response.sendRedirect("/?error=" + URLEncoder.encode(msg, StandardCharsets.UTF_8));
                }))
            .logout(l -> l
                .logoutSuccessUrl("/")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"))
            // CSRF protection stays ON; the SPA echoes the XSRF-TOKEN cookie in the X-XSRF-TOKEN header
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            // API calls without a session get 401 JSON-friendly status instead of a redirect to Google
            .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), new AntPathRequestMatcher("/api/**")));
        return http.build();
    }
}
