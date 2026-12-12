package co.sena.ecommerce.config;

import co.sena.ecommerce.service.CustomUserDetailsService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider();

        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository repository,
            AuthenticationManager authenticationManager)
            throws Exception {

        http
            .authenticationManager(authenticationManager)

            .csrf(csrf -> csrf
                .csrfTokenRepository(
                    CookieCsrfTokenRepository.withHttpOnlyFalse()
                )
            )

            .securityContext(context -> context
                .securityContextRepository(repository)
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/", "/index.html", "/styles.css",
                    "/app.js", "/favicon.ico", "/error",
                    "/login.html", "/registro.html", "/carrito.html",
                    "/assets/logo.svg", "/assets/favicon.svg"
                ).permitAll()

                .requestMatchers("/admin.html").hasRole("ADMIN")
                .requestMatchers("/cliente.html").authenticated()

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/productos",
                    "/api/productos/**",
                    "/api/auth/csrf"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/registro",
                    "/api/auth/login"
                ).permitAll()

                .requestMatchers(
                    "/api/productos/**",
                    "/api/productos",
                    "/api/admin/**",
                    "/api/usuarios/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                    "/api/pedidos/**",
                    "/api/carrito/**",
                    "/api/auth/me"
                ).authenticated()

                .anyRequest().denyAll()
            )

            .exceptionHandling(errors -> errors
                .authenticationEntryPoint(
                    (request, response, exception) ->
                        response.setStatus(401)
                )
                .accessDeniedHandler(
                    (request, response, exception) ->
                        response.setStatus(403)
                )
            )

            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler(
                    (request, response, authentication) ->
                        response.setStatus(204)
                )
            );

        return http.build();
    }
}