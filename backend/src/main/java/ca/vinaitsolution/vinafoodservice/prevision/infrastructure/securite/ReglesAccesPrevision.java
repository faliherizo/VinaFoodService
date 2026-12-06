package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module prevision (ADR 0007). */
@Component
public class ReglesAccesPrevision implements ReglesAcces {

    public static final String LIRE = PermissionPrevision.LIRE.code();
    public static final String ECRIRE = PermissionPrevision.ECRIRE.code();
    public static final String SAISIR_PRESENCES = PermissionPrevision.SAISIR_PRESENCES.code();
    public static final String PARAMETRER = PermissionPrevision.PARAMETRER.code();
    static final String CONTINGENTS = "/api/v1/prevision/contingents";
    static final String FACTEURS = "/api/v1/prevision/facteurs";
    static final String PARAMETRES = "/api/v1/prevision/parametres";
    static final String PARAMETRES_POPULARITE = "/api/v1/prevision/popularite/parametres";
    static final String PARAMETRES_QUANTITES = "/api/v1/prevision/quantites/parametres";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE, SAISIR_PRESENCES, PARAMETRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : paramètres de la prévision, de la popularité et des quantités du tenant. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, CONTINGENTS).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, CONTINGENTS, CONTINGENTS + "/*/cedules").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.GET, "/api/v1/prevision/previsions", "/api/v1/prevision/types", FACTEURS, PARAMETRES,
                        "/api/v1/prevision/popularites", PARAMETRES_POPULARITE, "/api/v1/prevision/quantites", PARAMETRES_QUANTITES)
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.PUT, "/api/v1/prevision/presences-reelles").hasAuthority(SAISIR_PRESENCES)
                .requestMatchers(HttpMethod.POST, FACTEURS).hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.DELETE, FACTEURS + "/*").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, PARAMETRES, PARAMETRES_POPULARITE, PARAMETRES_QUANTITES).hasAuthority(PARAMETRER);
    }
}
