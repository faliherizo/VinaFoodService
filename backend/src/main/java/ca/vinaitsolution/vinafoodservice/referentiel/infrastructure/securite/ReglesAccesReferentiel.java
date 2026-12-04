package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module referentiel (ADR 0007). */
@Component
public class ReglesAccesReferentiel implements ReglesAcces {

    public static final String LIRE = "referentiel.lire";
    public static final String ADMINISTRER = "referentiel.administrer";
    static final String TYPES = "/api/v1/referentiels/types-identifiant";
    static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    static final String RESOLUTIONS = "/api/v1/referentiels/resolutions";
    static final String DESIGNATIONS = "/api/v1/referentiels/designations";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ADMINISTRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : administration des référentiels du tenant. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(ADMINISTRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, TYPES).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, TYPES).hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, TYPES + "/*/activation", TYPES + "/*/desactivation")
                .hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, CATALOGUES, CATALOGUES + "/*", CATALOGUES + "/*/valeurs", CATALOGUES + "/*/correspondances",
                        RESOLUTIONS).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, CATALOGUES, CATALOGUES + "/*/valeurs",
                        CATALOGUES + "/*/valeurs/*/retrait", CATALOGUES + "/*/valeurs/*/suspension",
                        CATALOGUES + "/*/valeurs/*/reactivation", CATALOGUES + "/*/correspondances",
                        CATALOGUES + "/*/correspondances/*/remplacement").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, CATALOGUES + "/*", CATALOGUES + "/*/valeurs/*").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, DESIGNATIONS).hasAuthority(ADMINISTRER);
    }
}
