package edu.jhcp.springboot.commerce.config;

import edu.jhcp.springboot.commerce.security.SecurityProblemHandlers;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import jakarta.servlet.DispatcherType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Configuration
public class SecurityConfig {
    // Cuenta de práctica y comprobación de la contraseña durante el login.
    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder,
            @Value("${commerce.auth.username}") String username,
            @Value("${commerce.auth.password}") String password) {
        if (username.isBlank() || password.isBlank()) throw new IllegalArgumentException("Configura la cuenta de práctica.");
        // Es un directorio de usuarios Java, NO una base de datos H2.
        // BCrypt usa salt: encode no devuelve el mismo texto en cada ejecución.
        return new InMemoryUserDetailsManager(User.withUsername(username)
                .password(encoder.encode(password)).authorities("CATALOG_USER").build());
    }

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        // Spring inyecta el directorio de usuarios y el encoder que usará el proveedor.
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    // Firma del JWT al emitirlo y verificación al recibirlo.
    @Bean
    public SecretKey jwtKey(@Value("${commerce.jwt.secret}") String secret) {
        // La configuración recibe texto: UTF-8 lo convierte a los bytes usados por HS256.
        // No decodificamos Base64 ni modificamos el texto (por ejemplo, con trim).
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secret.isBlank() || bytes.length < 32) {
            throw new IllegalArgumentException("commerce.jwt.secret requiere texto no vacío de al menos 32 bytes UTF-8 (32 caracteres ASCII).");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey key, @Value("${commerce.jwt.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Para observar la expiración en clase no damos margen adicional de reloj.
        decoder.setJwtValidator(new org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(issuer),
                new JwtClaimValidator<Object>("exp", value -> value != null)));
        return decoder;
    }

    // Reglas de acceso que los filtros aplican antes de llegar al controller.
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProblemHandlers errors) throws Exception {
        return http
                // API con Bearer explícito: no autenticamos mediante cookies ni sesión.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(access -> access
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/admin.html", "/css/**", "/js/**", "/images/**",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**", "/api/categories", "/api/categories/**").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .oauth2ResourceServer(resource -> resource.jwt(jwt -> { })
                        .authenticationEntryPoint(errors).accessDeniedHandler(errors))
                .build();
    }
}
