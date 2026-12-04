package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module tarification (ADR 0007) : consulter, charger une liste de prix, et écrire (examiner une
 * ligne, régler le seuil, créer un contrat, convenir d'un prix). Toute autre route du module reste refusée par défaut.
 */
@Component
public class ReglesAccesTarification implements ReglesAcces {

    public static final String LIRE = PermissionTarification.LIRE.code();
    public static final String CHARGER = PermissionTarification.CHARGER.code();
    public static final String ECRIRE = PermissionTarification.ECRIRE.code();
    static final String TARIFICATION = "/api/v1/tarification";
    static final String LISTES = TARIFICATION + "/listes-prix";
    static final String LIGNE = LISTES + "/*/lignes/*";
    static final String CONTRATS = TARIFICATION + "/contrats";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, CHARGER, ECRIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, TARIFICATION + "/references", TARIFICATION + "/parametres",
                        TARIFICATION + "/quarantaine", LISTES, LISTES + "/*", LISTES + "/*/lignes", CONTRATS, CONTRATS + "/*")
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, LISTES).hasAuthority(CHARGER)
                .requestMatchers(HttpMethod.POST, LIGNE + "/acceptation", LIGNE + "/rejet", CONTRATS, CONTRATS + "/*/prix-convenus")
                .hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, TARIFICATION + "/parametres").hasAuthority(ECRIRE);
    }
}
