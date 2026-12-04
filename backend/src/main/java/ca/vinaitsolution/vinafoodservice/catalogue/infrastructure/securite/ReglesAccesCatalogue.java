package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module catalogue (ADR 0007). */
@Component
public class ReglesAccesCatalogue implements ReglesAcces {

    public static final String LIRE = PermissionCatalogue.LIRE.code();
    public static final String ECRIRE = PermissionCatalogue.ECRIRE.code();
    static final String CATALOGUE = "/api/v1/catalogue";
    static final String DENREES = CATALOGUE + "/denrees";
    static final String DENREE = DENREES + "/*";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, CATALOGUE + "/references", DENREES, DENREE).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, DENREES, DENREE + "/articles", DENREE + "/articles/*/retrait", DENREE + "/retrait")
                .hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, DENREE, DENREE + "/valeurs-nutritives", DENREE + "/conversions").hasAuthority(ECRIRE);
    }
}
