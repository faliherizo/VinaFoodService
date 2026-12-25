package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module approvisionnement (ADR 0007, 0122, 0130, 0203). */
@Component
public class ReglesAccesApprovisionnement implements ReglesAcces {

    public static final String LIRE = PermissionApprovisionnement.LIRE.code();
    public static final String ECRIRE = PermissionApprovisionnement.ECRIRE.code();
    public static final String VALIDER = PermissionApprovisionnement.VALIDER.code();
    public static final String CONFIGURER = PermissionApprovisionnement.CONFIGURER.code();
    public static final String RECEVOIR = PermissionApprovisionnement.RECEVOIR.code();
    static final String RACINE = "/api/v1/approvisionnement";
    static final String COMMANDES = RACINE + "/commandes";
    static final String COMMANDE = COMMANDES + "/*";
    static final String CANAL = RACINE + "/fournisseurs/*/canal";
    static final String RECEPTIONS = RACINE + "/receptions";
    static final String RECEPTION = COMMANDE + "/reception";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE, VALIDER, CONFIGURER, RECEVOIR);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/sites/*/besoins", RACINE + "/sites/*/fournisseurs", COMMANDES, COMMANDE,
                        COMMANDE + "/bon", CANAL, RECEPTIONS, RECEPTIONS + "/references", RECEPTION, RECEPTION + "/photos/*/contenu")
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, RECEPTION + "/lieux", RECEPTION + "/substituts").hasAuthority(RECEVOIR)
                .requestMatchers(HttpMethod.POST, COMMANDES, COMMANDE + "/soumission").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, COMMANDE + "/lignes/*").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.POST, COMMANDE + "/validation", COMMANDE + "/retour", COMMANDE + "/confirmation",
                        COMMANDE + "/annulation", COMMANDE + "/avenants", COMMANDE + "/renvoi").hasAuthority(VALIDER)
                .requestMatchers(HttpMethod.PUT, CANAL).hasAuthority(CONFIGURER)
                .requestMatchers(HttpMethod.POST, RECEPTION, RECEPTION + "/attestation", RECEPTION + "/reliquat/solde",
                        RECEPTION + "/lignes/*/photos").hasAuthority(RECEVOIR)
                .requestMatchers(HttpMethod.PUT, RECEPTION + "/lignes/*").hasAuthority(RECEVOIR);
    }
}
