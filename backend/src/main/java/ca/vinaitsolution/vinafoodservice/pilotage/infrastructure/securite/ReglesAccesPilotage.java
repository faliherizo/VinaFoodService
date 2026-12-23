package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.SessionDuTenant;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module pilotage (ADR 0007). La portée d'organisation filtre chaque site, et un site
 * n'entre dans un rapport que si l'utilisateur y lit aussi les coûts (ADR 0101, 0128). Le tableau de bord est ouvert à toute
 * session du tenant, jamais à la console de la plateforme (403, VF-84) : chaque indicateur y exige les permissions de lecture de
 * sa source, site par site (ADR 0141) ; de même, chaque type d'alerte n'est calculé que sur les sites où sa source est lisible,
 * et seule une alerte lisible s'accuse (ADR 0149). Les paramètres des alertes exigent leur configuration. Les anomalies de
 * saisie (VF-31, ADR 0155) exigent leur lecture, comme leur export (VF-83), et chaque détecteur la lecture de sa source sur le
 * site ; leur traitement est vérifié site par site, leurs paramètres exigent leur configuration sur tout le tenant. Chacun gère
 * son abonnement aux alertes et lit ses seuls avis (VF-50, ADR 0178) ; les abonnements des rôles exigent la configuration des
 * alertes. Le compteur de mes avis non lus suit la même règle (VF-56), comme le canal de mes avis (VF-59) et le flux de ce
 * compteur (VF-77, ADR 0194) ; le plafond des courriels d'avis exige la configuration des alertes.
 */
@Component
public class ReglesAccesPilotage implements ReglesAcces {

    public static final String LIRE = PermissionPilotage.LIRE.code();
    public static final String CONFIGURER_ALERTES = PermissionPilotage.CONFIGURER_ALERTES.code();
    static final String RACINE = "/api/v1/pilotage";
    static final String RAPPORTS = RACINE + "/rapports/couts";
    static final String TABLEAU = RACINE + "/tableau-de-bord";
    static final String ALERTES = RACINE + "/alertes";
    public static final String LIRE_ANOMALIES = PermissionPilotage.LIRE_ANOMALIES.code();
    public static final String TRAITER_ANOMALIES = PermissionPilotage.TRAITER_ANOMALIES.code();
    public static final String CONFIGURER_ANOMALIES = PermissionPilotage.CONFIGURER_ANOMALIES.code();
    static final String ANOMALIES = RACINE + "/anomalies";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, CONFIGURER_ALERTES, LIRE_ANOMALIES, TRAITER_ANOMALIES, CONFIGURER_ANOMALIES);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, TABLEAU, ALERTES).access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.POST, ALERTES + "/accuses").access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.GET, ALERTES + "/abonnements/moi", ALERTES + "/avis", ALERTES + "/avis/non-lus")
                .access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.GET, ALERTES + "/avis/non-lus/flux").access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.PUT, ALERTES + "/abonnements/moi").access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.POST, ALERTES + "/avis/*/lecture").access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.GET, ALERTES + "/avis/canal").access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.PUT, ALERTES + "/avis/canal").access(SessionDuTenant::verifier)
                .requestMatchers(HttpMethod.GET, ALERTES + "/avis/plafond-courriels").hasAuthority(CONFIGURER_ALERTES)
                .requestMatchers(HttpMethod.PUT, ALERTES + "/avis/plafond-courriels").hasAuthority(CONFIGURER_ALERTES)
                .requestMatchers(HttpMethod.GET, ALERTES + "/abonnements/roles").hasAuthority(CONFIGURER_ALERTES)
                .requestMatchers(HttpMethod.PUT, ALERTES + "/abonnements/roles/*").hasAuthority(CONFIGURER_ALERTES)
                .requestMatchers(HttpMethod.GET, ALERTES + "/parametres", ALERTES + "/denrees").hasAuthority(CONFIGURER_ALERTES)
                .requestMatchers(HttpMethod.PUT, ALERTES + "/parametres").hasAuthority(CONFIGURER_ALERTES)
                .requestMatchers(HttpMethod.GET, ANOMALIES, ANOMALIES + "/export.csv").hasAuthority(LIRE_ANOMALIES)
                .requestMatchers(HttpMethod.POST, ANOMALIES + "/traitements").hasAuthority(TRAITER_ANOMALIES)
                .requestMatchers(HttpMethod.GET, ANOMALIES + "/parametres").hasAuthority(CONFIGURER_ANOMALIES)
                .requestMatchers(HttpMethod.PUT, ANOMALIES + "/parametres").hasAuthority(CONFIGURER_ANOMALIES)
                .requestMatchers(HttpMethod.GET, RACINE + "/references", RAPPORTS, RAPPORTS + "/evolution",
                RAPPORTS + "/export.csv", RAPPORTS + "/export.pdf").hasAuthority(LIRE);
    }
}
