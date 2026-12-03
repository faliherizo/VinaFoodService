package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import jakarta.servlet.DispatcherType;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

/**
 * Routes techniques publiques : sonde de santé (sans détail) et rendu des erreurs internes (répartition ERROR du conteneur). La page
 * {@code /error} n'est plus servie en accès direct (écart E-13) : la demande tombe sous le refus par défaut.
 */
@Component
public class ReglesAccesTechniques implements ReglesAcces {

    /** SLI par tenant (ST-12 b, règle 3) : réservés au collecteur de l'exploitation, muni d'un jeton de plateforme. */
    public static final String SLI = "plateforme.sli.lire";

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.GET, "/actuator/prometheus").hasAuthority(SLI)
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
    }
}
