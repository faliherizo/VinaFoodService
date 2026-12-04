package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.valeur.PermissionPortabilite;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission de l'export complet (MT-09 a) : demander l'archive, consulter le registre. */
@Component
public class ReglesAccesPortabilite implements ReglesAcces {

    public static final String EXPORTER = PermissionPortabilite.EXPORTER.code();
    static final String EXPORTS = "/api/v1/portabilite/exports";

    @Override
    public Set<String> permissions() {
        return Set.of(EXPORTER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : export de toutes les données du tenant. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(EXPORTER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, EXPORTS).hasAuthority(EXPORTER).requestMatchers(HttpMethod.POST, EXPORTS).hasAuthority(EXPORTER);
    }
}
