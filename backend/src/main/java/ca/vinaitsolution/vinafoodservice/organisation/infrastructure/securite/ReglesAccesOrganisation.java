package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module organisation (ADR 0007). */
@Component
public class ReglesAccesOrganisation implements ReglesAcces {

    public static final String LIRE = PermissionOrganisation.LIRE.code();
    public static final String ADMINISTRER = PermissionOrganisation.ADMINISTRER.code();
    static final String INSTALLATIONS = "/api/v1/installations";
    static final String REGIONS = "/api/v1/regions";
    static final String PARTENAIRES = "/api/v1/organisations-partenaires";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ADMINISTRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : administration des installations, régions et organisations partenaires. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(ADMINISTRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, INSTALLATIONS, INSTALLATIONS + "/types", INSTALLATIONS + "/types-lieux",
                        INSTALLATIONS + "/parametres", INSTALLATIONS + "/*/lieux-stockage", REGIONS, PARTENAIRES,
                        PARTENAIRES + "/*/affectations", INSTALLATIONS + "/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.PUT, INSTALLATIONS + "/*").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, INSTALLATIONS, INSTALLATIONS + "/parametres", INSTALLATIONS + "/*/lieux-stockage",
                        INSTALLATIONS + "/*/fermeture", REGIONS, PARTENAIRES, PARTENAIRES + "/*/affectations",
                        PARTENAIRES + "/*/affectations/*/fin").hasAuthority(ADMINISTRER);
    }
}
