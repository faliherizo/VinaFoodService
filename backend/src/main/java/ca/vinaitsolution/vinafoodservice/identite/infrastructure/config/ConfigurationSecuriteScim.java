package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.VerifierJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.debit.adaptateur.LimiteDebitMemoireAdaptateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.proprietes.ProprietesScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite.FiltreJetonScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite.ReglesAccesScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite.ReponseErreurScim;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import java.util.Map;

/**
 * Chaîne de sécurité propre au point SCIM (ADR 0111), placée avant la chaîne commune : elle n'accepte que le jeton SCIM d'un tenant ;
 * un jeton OIDC n'y ouvre rien, et le jeton SCIM n'ouvre rien ailleurs. Sans session ni cookie, donc sans CSRF ; refus au format
 * SCIM (RFC 7644 §3.12), que lit le client de provisionnement. Le quota par tenant a son propre compteur, distinct du bean
 * {@link LimiteDebit} de la connexion locale : les deux ne partagent ni quotas ni clés.
 */
@Configuration
public class ConfigurationSecuriteScim {

    /** Avant la chaîne commune, qui reçoit toute autre requête. */
    static final int ORDRE = 1;

    @Bean
    @Order(ORDRE)
    SecurityFilterChain chaineScim(HttpSecurity http, VerifierJetonScimGestionnaire verification, ProprietesScim proprietes,
                                   Horloge horloge) throws Exception {
        http.securityMatcher(ReglesAccesScim.CHEMIN + "/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(ReglesAccesScim::appliquer)
                .addFilterBefore(new FiltreJetonScim(verification, limite(proprietes, horloge)), AnonymousAuthenticationFilter.class)
                .exceptionHandling(erreurs -> erreurs
                        .authenticationEntryPoint((requete, reponse, exception) -> ReponseErreurScim.nonAuthentifie(reponse))
                        .accessDeniedHandler((requete, reponse, exception) -> ReponseErreurScim.refuse(reponse)));
        return http.build();
    }

    static LimiteDebit limite(ProprietesScim proprietes, Horloge horloge) {
        ProprietesScim.Quota quota = proprietes.parTenant();
        return new LimiteDebitMemoireAdaptateur(Map.of(CleDebit.Portee.SCIM_TENANT,
                new LimiteDebitMemoireAdaptateur.Quota(quota.maximum(), quota.fenetre())), horloge);
    }
}
