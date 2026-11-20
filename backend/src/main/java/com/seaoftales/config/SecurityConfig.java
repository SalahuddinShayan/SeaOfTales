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
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/auth/**", "/api/invitations/validate", "/api/identity/options").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/reactions/**").permitAll()
                        .requestMatchers("/api/reactions/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/comments/**").permitAll()
                        .requestMatchers("/api/comments/**").authenticated()
                        .requestMatchers("/api/admin/comment-reports/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/wallet-credits/**").hasRole("ADMIN")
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
        return http.build();
    }
}
