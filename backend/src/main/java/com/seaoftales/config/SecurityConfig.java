package com.seaoftales.config;

import com.seaoftales.identity.service.IdentityService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.ConcurrentSessionFilter;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.util.StringUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.function.Supplier;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(IdentityService identity) {
        return username -> {
            var user = identity.find(username);
            return User.withUsername(user.getUsername())
                    .password(user.getPasswordHash())
                    .roles(user.getRole().name())
                    .disabled(!user.isEnabled())
                    .build();
        };
    }

    @Bean
    CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");
        return repository;
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, CookieCsrfTokenRepository csrfTokenRepository,
                                             SessionRegistry sessionRegistry) throws Exception {
        http.csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/auth/**", "/api/invitations/validate", "/api/identity/options").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/reactions/**").permitAll()
                        .requestMatchers("/api/reactions/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/comments/**").permitAll()
                        .requestMatchers("/api/comments/**").authenticated()
                        .requestMatchers("/api/admin/comment-reports/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/wallet-credits/**").hasRole("ADMIN")
                        .requestMatchers("/api/terminology/**").hasRole("ADMIN")
                        .requestMatchers("/api/prompt-instructions/**").hasRole("ADMIN")
                        .requestMatchers("/api/author-gifts/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/chapters/purchases/me").authenticated()
                        .requestMatchers("/api/wallet/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/chapters/*/purchase").authenticated()
                        .requestMatchers("/api/library/**").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/api/profiles/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/novels").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/novels/*/chapters").hasAnyRole("EDITOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/chapters").hasRole("ADMIN")
                        .requestMatchers("/api/chapters/**").hasAnyRole("EDITOR", "ADMIN")
                        .requestMatchers("/api/invitations/**", "/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/author/**").hasRole("AUTHOR")
                        .requestMatchers("/api/editor/**").hasAnyRole("EDITOR", "ADMIN")
                        .anyRequest().permitAll())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)));
        http.addFilterAt(new ConcurrentSessionFilter(sessionRegistry,
                event -> event.getResponse().setStatus(HttpServletResponse.SC_UNAUTHORIZED)), ConcurrentSessionFilter.class);
        return http.build();
    }

    private static final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {
        private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();
        private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();

        @Override
        public void handle(HttpServletRequest request, HttpServletResponse response,
                           Supplier<CsrfToken> deferredCsrfToken) {
            xor.handle(request, response, deferredCsrfToken);
            deferredCsrfToken.get();
        }

        @Override
        public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
            String headerValue = request.getHeader(csrfToken.getHeaderName());
            return StringUtils.hasText(headerValue)
                    ? plain.resolveCsrfTokenValue(request, csrfToken)
                    : xor.resolveCsrfTokenValue(request, csrfToken);
        }
    }
}
