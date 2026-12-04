package ca.vinaitsolution.vinafoodservice.retention.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.PermissionRetention;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission de la conservation (MT-08 b et c) : durées, registre, dispositions ; archive par une permission distincte. */
@Component
public class ReglesAccesRetention implements ReglesAcces {

    public static final String ADMINISTRER = PermissionRetention.ADMINISTRER.code();
    public static final String ARCHIVES_LIRE = PermissionRetention.ARCHIVES_LIRE.code();
    static final String RACINE = "/api/v1/retention";

    @Override
    public Set<String> permissions() {
        return Set.of(ADMINISTRER, ARCHIVES_LIRE);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : politique de rétention, purges et lecture des archives. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(ADMINISTRER, ARCHIVES_LIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/politique", RACINE + "/purges", RACINE + "/dispositions")
                .hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, RACINE + "/politique", RACINE + "/dispositions", RACINE + "/dispositions/*/approbation")
                .hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, RACINE + "/archives", RACINE + "/archives/*").hasAuthority(ARCHIVES_LIRE);
    }
}
