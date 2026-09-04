package com.ruralmart.config;

import com.ruralmart.security.JwtAccessDeniedHandler;
import com.ruralmart.security.JwtAuthenticationEntryPoint;
import com.ruralmart.security.JwtAuthenticationFilter;
import com.ruralmart.service.impl.ProductServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
                          JwtAccessDeniedHandler jwtAccessDeniedHandler) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.jwtAccessDeniedHandler = jwtAccessDeniedHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Spring Security 7: DaoAuthenticationProvider no longer has a no-arg
    // constructor / setUserDetailsService(...) - the UserDetailsService is
    // now supplied via constructor. Ties CustomUserDetailsService + the
    // BCrypt PasswordEncoder together for AuthenticationManager.authenticate(...),
    // used by UserServiceImpl.login() (see requirement 10). This also
    // means the standard account-status checks
    // (isEnabled/isAccountNonLocked/isAccountNonExpired/isCredentialsNonExpired)
    // are enforced automatically at login.
    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            ProductServiceImpl.CustomUserDetailsService customUserDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {

        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .cors(cors -> {})
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/cart/**")
                        .hasAuthority("CUSTOMER")
                        .requestMatchers(HttpMethod.PATCH, "/api/orders/*/status")
                        .hasAuthority("ADMIN")
                        .requestMatchers("/api/orders/**")
                        .hasAuthority("CUSTOMER")
                        .requestMatchers("/error").permitAll()   // NEW - let real error bodies (400, 500, etc.) through untouched

                        .requestMatchers(HttpMethod.GET, "/api/products/my-shop").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/products/dashboard").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/products").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/products/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/products/**").hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/products/**")
                        .hasAnyAuthority("ADMIN", "CUSTOMER")

                        .requestMatchers("/api/shops/**").hasAuthority("ADMIN")

                        .requestMatchers("/api/users/**").hasAnyAuthority("ADMIN", "CUSTOMER")

                        .anyRequest().authenticated())

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}