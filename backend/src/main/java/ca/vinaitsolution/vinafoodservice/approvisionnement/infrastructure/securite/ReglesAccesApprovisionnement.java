package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module approvisionnement (ADR 0007, 0122). */
@Component
public class ReglesAccesApprovisionnement implements ReglesAcces {

    public static final String LIRE = PermissionApprovisionnement.LIRE.code();
    public static final String ECRIRE = PermissionApprovisionnement.ECRIRE.code();
    public static final String VALIDER = PermissionApprovisionnement.VALIDER.code();
    public static final String CONFIGURER = PermissionApprovisionnement.CONFIGURER.code();
    static final String RACINE = "/api/v1/approvisionnement";
    static final String COMMANDES = RACINE + "/commandes";
    static final String COMMANDE = COMMANDES + "/*";
    static final String CANAL = RACINE + "/fournisseurs/*/canal";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE, VALIDER, CONFIGURER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/sites/*/besoins", RACINE + "/sites/*/fournisseurs", COMMANDES, COMMANDE,
                        COMMANDE + "/bon", CANAL).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, COMMANDES, COMMANDE + "/soumission").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, COMMANDE + "/lignes/*").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.POST, COMMANDE + "/validation", COMMANDE + "/retour").hasAuthority(VALIDER)
                .requestMatchers(HttpMethod.PUT, CANAL).hasAuthority(CONFIGURER);
    }
}
