package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.VerifierJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite.FiltreJetonScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite.ReglesAccesScim;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Chaîne de sécurité propre au point SCIM (ADR 0111), placée avant la chaîne commune : elle n'accepte que le jeton SCIM d'un tenant ;
 * un jeton OIDC n'y ouvre rien, et le jeton SCIM n'ouvre rien ailleurs. Sans session ni cookie, donc sans CSRF ; refus au format
 * commun ({@code TraitementErreursController}).
 */
@Configuration
public class ConfigurationSecuriteScim {

    /** Avant la chaîne commune, qui reçoit toute autre requête. */
    static final int ORDRE = 1;

    @Bean
    @Order(ORDRE)
    SecurityFilterChain chaineScim(HttpSecurity http, VerifierJetonScimGestionnaire verification,
                                   @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolveur) throws Exception {
        AuthenticationEntryPoint nonAuthentifie = (requete, reponse, exception) ->
                resolveur.resolveException(requete, reponse, null, exception);
        AccessDeniedHandler refuse = (requete, reponse, exception) -> resolveur.resolveException(requete, reponse, null, exception);
        http.securityMatcher(ReglesAccesScim.CHEMIN + "/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(ReglesAccesScim::appliquer)
                .addFilterBefore(new FiltreJetonScim(verification), AnonymousAuthenticationFilter.class)
                .exceptionHandling(erreurs -> erreurs.authenticationEntryPoint(nonAuthentifie).accessDeniedHandler(refuse));
        return http.build();
    }
}
