package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module pilotage (ADR 0007) : lecture seule. La portée d'organisation filtre chaque site, et un site
 * n'entre dans un rapport que si l'utilisateur y lit aussi les coûts (ADR 0101, 0128). Le tableau de bord est ouvert à tout
 * utilisateur authentifié du tenant : chaque indicateur y exige les permissions de lecture de sa source, site par site (ADR 0141).
 */
@Component
public class ReglesAccesPilotage implements ReglesAcces {

    public static final String LIRE = PermissionPilotage.LIRE.code();
    static final String RACINE = "/api/v1/pilotage";
    static final String RAPPORTS = RACINE + "/rapports/couts";
    static final String TABLEAU = RACINE + "/tableau-de-bord";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, TABLEAU).authenticated()
                .requestMatchers(HttpMethod.GET, RACINE + "/references", RAPPORTS, RAPPORTS + "/evolution",
                RAPPORTS + "/export.csv", RAPPORTS + "/export.pdf").hasAuthority(LIRE);
    }
}
