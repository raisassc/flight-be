package apap.ti._5.flight_2306165755_be.security;

import apap.ti._5.flight_2306165755_be.security.jwt.JwtTokenFilter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class WebSecurityConfig {

    @Value("${CORS_ALLOWED_ORIGINS}")
    private String allowedOrigins;
    private final JwtTokenFilter jwtTokenFilter;

    @Autowired
    private ApiKeyFilter apiKeyFilter;

    public WebSecurityConfig(JwtTokenFilter jwtTokenFilter) {
        this.jwtTokenFilter = jwtTokenFilter;
    }

    @Bean
    public SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .addFilterBefore(apiKeyFilter, UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/home").hasAnyAuthority("SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/airplanes/all").hasAnyAuthority("SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/airplanes/create").hasAnyAuthority("SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/airplanes/*/delete").hasAnyAuthority("SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/flights/all").hasAnyAuthority("CUSTOMER", "SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/flights/*").hasAnyAuthority("CUSTOMER", "SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/flights/create").hasAnyAuthority("SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/flights/*/update").hasAnyAuthority("SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/flight/*/delete").hasAnyAuthority("SUPERADMIN", "FLIGHT_AIRLINE")
            .requestMatchers("/api/flights/reminder").permitAll()
            .requestMatchers("/api/bookings").hasAnyAuthority("CUSTOMER","SUPERADMIN","FLIGHT_AIRLINE")
            .requestMatchers("/api/bookings/*").hasAnyAuthority("CUSTOMER","SUPERADMIN")
            .requestMatchers("/api/bookings/create").hasAnyAuthority("CUSTOMER","SUPERADMIN")
            .requestMatchers("/api/bookings/*/update").hasAnyAuthority("CUSTOMER","SUPERADMIN")
            .requestMatchers("/api/top-up").hasAnyAuthority("CUSTOMER","SUPERADMIN")
            .requestMatchers("/api/top-up/**").hasAnyAuthority("CUSTOMER","SUPERADMIN")
            .requestMatchers("/api/payment-methods").hasAnyAuthority("SUPERADMIN", "CUSTOMER")
            .requestMatchers("/api/payment-methods/**").hasAnyAuthority("SUPERADMIN")
            .requestMatchers("/api/passengers/**").permitAll()
            .requestMatchers("/api/class-flight/**").permitAll()
            .anyRequest().authenticated()
        )
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(jwtTokenFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(e -> e
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                .accessDeniedHandler((req, res, ex) -> {
                    res.setStatus(HttpStatus.FORBIDDEN.value());
                    res.getWriter().write("Anda Tidak Memiliki Akses ke Endpoint Ini!");
                })
            );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(allowedOrigins.split(",")));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
}
