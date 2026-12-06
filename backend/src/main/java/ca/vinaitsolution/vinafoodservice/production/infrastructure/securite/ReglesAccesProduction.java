package ca.vinaitsolution.vinafoodservice.production.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PermissionProduction;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module production (ADR 0007) ; la portée d'organisation filtre chaque site (ADR 0101). */
@Component
public class ReglesAccesProduction implements ReglesAcces {

    public static final String LIRE = PermissionProduction.LIRE.code();
    public static final String ENREGISTRER = PermissionProduction.ENREGISTRER.code();
    public static final String PARAMETRER = PermissionProduction.PARAMETRER.code();
    static final String RACINE = "/api/v1/production";
    static final String SURPLUS = RACINE + "/surplus";
    static final String PERTES = RACINE + "/pertes";
    static final String PARAMETRES = RACINE + "/parametres";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ENREGISTRER, PARAMETRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : paramètres de production du tenant. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/references", RACINE + "/mets", RACINE + "/denrees",
                        RACINE + "/journee", SURPLUS, PERTES, PARAMETRES).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.PUT, RACINE + "/productions").hasAuthority(ENREGISTRER)
                .requestMatchers(HttpMethod.POST, SURPLUS, PERTES, PERTES + "/*/corrections").hasAuthority(ENREGISTRER)
                .requestMatchers(HttpMethod.PUT, PARAMETRES).hasAuthority(PARAMETRER);
    }
}
