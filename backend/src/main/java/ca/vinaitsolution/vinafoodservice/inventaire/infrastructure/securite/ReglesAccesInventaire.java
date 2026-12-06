package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module inventaire (ADR 0007) ; la portée par site est contrôlée par les gestionnaires (ADR 0101). */
@Component
public class ReglesAccesInventaire implements ReglesAcces {

    public static final String LIRE = PermissionInventaire.LIRE.code();
    public static final String ECRIRE = PermissionInventaire.ECRIRE.code();
    public static final String CONFIGURER = PermissionInventaire.CONFIGURER.code();
    static final String INVENTAIRE = "/api/v1/inventaire";
    static final String SITE = INVENTAIRE + "/sites/*";
    static final String PRISE = INVENTAIRE + "/prises/*";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE, CONFIGURER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, INVENTAIRE + "/references", INVENTAIRE + "/parametres", INVENTAIRE + "/valeurs",
                        SITE, SITE + "/denrees", SITE + "/mouvements", SITE + "/bilan", SITE + "/prises", PRISE, PRISE + "/lignes",
                        SITE + "/lots", SITE + "/congelations", SITE + "/references-congelation")
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, SITE + "/ajustements", SITE + "/prises", PRISE + "/terminer", SITE + "/lots",
                        SITE + "/congelations", INVENTAIRE + "/congelations/*/retraits").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, PRISE + "/lignes/*").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, INVENTAIRE + "/parametres").hasAuthority(CONFIGURER);
    }
}
