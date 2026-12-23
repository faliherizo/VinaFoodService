package ca.vinaitsolution.vinafoodservice.incident.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.PermissionIncident;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission des événements de sécurité (ST-12 a) : seuils, registre, rubriques, clôture. */
@Component
public class ReglesAccesIncident implements ReglesAcces {

    public static final String GERER = PermissionIncident.GERER.code();
    static final String RACINE = "/api/v1/securite";

    @Override
    public Set<String> permissions() {
        return Set.of(GERER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : seuils et événements de sécurité. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(GERER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/seuils", RACINE + "/evenements", RACINE + "/evenements/*").hasAuthority(GERER)
                .requestMatchers(HttpMethod.PUT, RACINE + "/seuils").hasAuthority(GERER)
                .requestMatchers(HttpMethod.POST, RACINE + "/evenements/*/rubriques", RACINE + "/evenements/*/cloture")
                .hasAuthority(GERER);
    }
}
