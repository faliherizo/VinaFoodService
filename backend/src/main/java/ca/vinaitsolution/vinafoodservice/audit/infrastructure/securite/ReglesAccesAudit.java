package ca.vinaitsolution.vinafoodservice.audit.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.PermissionAudit;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du journal de configuration (MT-05) : consulter et vérifier, exporter. */
@Component
public class ReglesAccesAudit implements ReglesAcces {

    public static final String LIRE = PermissionAudit.CONFIGURATION_LIRE.code();
    public static final String EXPORTER = PermissionAudit.CONFIGURATION_EXPORTER.code();
    public static final String CONSULTATIONS = PermissionAudit.CONSULTATIONS_LIRE.code();
    public static final String PREUVES = PermissionAudit.PREUVES_EXPORTER.code();
    static final String RACINE = "/api/v1/audit/configuration";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, EXPORTER, CONSULTATIONS, PREUVES);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : journaux et preuves d'audit, en lecture comme en export. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(LIRE, EXPORTER, CONSULTATIONS, PREUVES);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE, RACINE + "/versions", RACINE + "/verification").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, RACINE + "/exports").hasAuthority(EXPORTER)
                .requestMatchers(HttpMethod.GET, "/api/v1/audit/consultations").hasAuthority(CONSULTATIONS)
                .requestMatchers(HttpMethod.GET, "/api/v1/audit/isolement").hasAuthority(PREUVES)
                .requestMatchers(HttpMethod.POST, "/api/v1/audit/preuves").hasAuthority(PREUVES);
    }
}
