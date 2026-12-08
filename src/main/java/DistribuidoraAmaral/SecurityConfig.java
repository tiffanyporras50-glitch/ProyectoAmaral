package DistribuidoraAmaral;

import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService users(DataSource dataSource) {

        JdbcUserDetailsManager usuarios =
                new JdbcUserDetailsManager(dataSource);

        usuarios.setUsersByUsernameQuery("""
            SELECT username, password, activo
            FROM usuario
            WHERE username = ?
            """);

        usuarios.setAuthoritiesByUsernameQuery("""
            SELECT u.username, CONCAT('ROLE_', r.nombre)
            FROM usuario u
            INNER JOIN usuario_rol ur
                ON u.id_usuario = ur.id_usuario
            INNER JOIN rol r
                ON ur.id_rol = r.id_rol
            WHERE u.username = ?
            """);

        return usuarios;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http.authorizeHttpRequests(reglas -> reglas

                .requestMatchers(
                        "/",
                        "/login",
                        "/catalogo",
                        "/catalogo/**",
                        "/webjars/**",
                        "/css/**",
                        "/js/**",
                        "/img/**",
                        "/images/**",
                        "/error"
                ).permitAll()

                .requestMatchers(
                        "/usuarios",
                        "/usuarios/**",
                        "/usuario/**",
                        "/producto/**",
                        "/categoria/**",
                        "/pedido/**"
                ).hasRole("ADMIN")

                .requestMatchers(
                        "/inventario/**"
                ).hasRole("BODEGUERO")

                .requestMatchers("/cliente/**")
                    .hasRole("CLIENTE")

                .requestMatchers("/carrito/**", "/paypal/**")
                    .hasRole("CLIENTE")

                .requestMatchers("/bodega/**")
                    .hasRole("BODEGUERO")

                

                

                .requestMatchers("/rutas", "/rutas/**")
                    .hasRole("ADMIN")

                .requestMatchers("/chofer", "/chofer/**")
                    .hasRole("CHOFER")

                .requestMatchers("/vendedor", "/vendedor/**")
                    .hasRole("VENDEDOR")

                .anyRequest().authenticated()
        )

        .formLogin(login -> login
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error")
                .permitAll()
        )

        .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
        );

        return http.build();
    }
}
