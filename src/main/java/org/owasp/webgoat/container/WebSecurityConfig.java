/*
 * SPDX-FileCopyrightText: Copyright © 2016 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import lombok.AllArgsConstructor;
import org.owasp.webgoat.container.users.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

/** Security configuration for WebGoat. */
@Configuration
@AllArgsConstructor
@EnableWebSecurity
public class WebSecurityConfig {

  /**
   * Content-Security-Policy adaptée à WebGoat : l'interface utilise encore des scripts et des
   * styles inline, d'où 'unsafe-inline' et 'unsafe-eval'. Les sources restent limitées au site.
   */
  private static final String CONTENT_SECURITY_POLICY =
      "default-src 'self'; "
          + "script-src 'self' 'unsafe-inline' 'unsafe-eval'; "
          + "style-src 'self' 'unsafe-inline' https://code.jquery.com; "
          + "img-src 'self' data:; "
          + "font-src 'self' data:; "
          + "object-src 'none'; "
          + "base-uri 'self'; "
          + "frame-ancestors 'self'";

  /** Interdit l'accès à la caméra, au micro, à la position et au paiement. */
  private static final String PERMISSIONS_POLICY =
      "camera=(), microphone=(), geolocation=(), payment=()";

  private final UserService userDetailsService;

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        "/favicon.ico",
                        "/css/**",
                        "/images/**",
                        "/js/**",
                        "/webjars/**",
                        "/proxy.pac",
                        "/registration",
                        "/register.mvc",
                        "/actuator/**")
                    .permitAll()
                    // Lessons deliver mail by POSTing to the mailbox over HTTP (RestTemplate),
                    // which carries no session, so the receiving endpoint must be public. Reading
                    // the mailbox (GET /mail) stays authenticated so users only see their own mail.
                    .requestMatchers(HttpMethod.POST, "/mail")
                    .permitAll()
                    // The prompt injection lesson's MCP server is called by the learner's own AI
                    // assistant, which carries no session. A per-user token in the path
                    // identifies the learner instead.
                    .requestMatchers("/PromptInjection/mcp/**")
                    .permitAll()
                    // Administration endpoints: restricted to WEBGOAT_ADMIN only.
                    .requestMatchers("/service/admin/**")
                    .hasAuthority("WEBGOAT_ADMIN")
                    .anyRequest()
                    .authenticated())
        .formLogin(
            login ->
                login
                    .loginPage("/login")
                    .defaultSuccessUrl("/welcome.mvc", true)
                    .usernameParameter("username")
                    .passwordParameter("password")
                    .permitAll())
        .oauth2Login(
            oidc -> {
              oidc.defaultSuccessUrl("/login-oauth.mvc");
              oidc.loginPage("/login");
            })
        .logout(logout -> logout.deleteCookies("JSESSIONID").invalidateHttpSession(true))
        .csrf(csrf -> csrf.disable())
        // Workshop 4 : en-têtes de sécurité HTTP (auparavant tous désactivés).
        // Spring ajoute aussi X-Content-Type-Options: nosniff par défaut.
        .headers(
            headers ->
                headers
                    .cacheControl(cache -> cache.disable())
                    .frameOptions(frame -> frame.sameOrigin())
                    .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                    .addHeaderWriter(header("Permissions-Policy", PERMISSIONS_POLICY))
                    .addHeaderWriter(header("Cross-Origin-Opener-Policy", "same-origin"))
                    .addHeaderWriter(header("Cross-Origin-Embedder-Policy", "require-corp"))
                    .addHeaderWriter(header("Cross-Origin-Resource-Policy", "same-origin")))
        .exceptionHandling(
            handling ->
                handling.authenticationEntryPoint(new AjaxAuthenticationEntryPoint("/login")))
        .build();
  }

  private static StaticHeadersWriter header(String name, String value) {
    return new StaticHeadersWriter(name, value);
  }

  @Autowired
  public void configureGlobal(AuthenticationManagerBuilder auth) throws Exception {
    auth.userDetailsService(userDetailsService);
  }

  @Bean
  @Primary
  public UserDetailsService userDetailsServiceBean() {
    return userDetailsService;
  }

  @Bean
  public AuthenticationManager authenticationManager(
      AuthenticationConfiguration authenticationConfiguration) throws Exception {
    return authenticationConfiguration.getAuthenticationManager();
  }

  @Bean
  public NoOpPasswordEncoder passwordEncoder() {
    return (NoOpPasswordEncoder) NoOpPasswordEncoder.getInstance();
  }
}
