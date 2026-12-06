package ca.vinaitsolution.vinafoodservice.finance.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module finance (ADR 0007) ; la portée d'organisation filtre chaque site (ADR 0101) : l'émetteur pour
 * envoyer et décider, le bénéficiaire pour recevoir, l'un ou l'autre pour lire.
 */
@Component
public class ReglesAccesFinance implements ReglesAcces {

    public static final String LIRE = PermissionFinance.LIRE.code();
    public static final String TRANSFERER = PermissionFinance.TRANSFERER.code();
    public static final String APPROUVER = PermissionFinance.APPROUVER.code();
    public static final String PARAMETRER = PermissionFinance.PARAMETRER.code();
    static final String RACINE = "/api/v1/finance";
    static final String TRANSFERTS = RACINE + "/transferts";
    static final String PARAMETRES = RACINE + "/parametres";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, TRANSFERER, APPROUVER, PARAMETRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : paramètres financiers du tenant. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/references", RACINE + "/denrees", RACINE + "/mets", TRANSFERTS,
                        TRANSFERTS + "/*", PARAMETRES).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, TRANSFERTS, TRANSFERTS + "/*/reception").hasAuthority(TRANSFERER)
                .requestMatchers(HttpMethod.POST, TRANSFERTS + "/*/approbation", TRANSFERTS + "/*/refus").hasAuthority(APPROUVER)
                .requestMatchers(HttpMethod.PUT, PARAMETRES).hasAuthority(PARAMETRER);
    }
}
