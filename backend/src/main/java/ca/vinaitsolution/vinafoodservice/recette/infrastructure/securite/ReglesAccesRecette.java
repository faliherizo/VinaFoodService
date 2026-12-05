package ca.vinaitsolution.vinafoodservice.recette.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du bottin de recettes (ADR 0007) ; toute autre route du module est refusée par défaut. */
@Component
public class ReglesAccesRecette implements ReglesAcces {

    public static final String LIRE = PermissionRecette.LIRE.code();
    public static final String ECRIRE = PermissionRecette.ECRIRE.code();
    public static final String PROPOSER = PermissionRecette.PROPOSER.code();
    public static final String APPROUVER = PermissionRecette.APPROUVER.code();
    static final String MODULE = "/api/v1/recette";
    static final String RECETTES = MODULE + "/recettes";
    static final String RECETTE = RECETTES + "/*";
    static final String PHOTOS = RECETTE + "/photos";
    static final String PARAMETRES_NUTRITION = MODULE + "/nutrition/parametres";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE, PROPOSER, APPROUVER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, MODULE + "/denrees").hasAuthority(PROPOSER)
                .requestMatchers(HttpMethod.GET, MODULE + "/references", RECETTES, RECETTE, RECETTE + "/versions/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, PHOTOS, PHOTOS + "/*/contenu").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, PARAMETRES_NUTRITION, RECETTE + "/versions/*/nutrition").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.PUT, PARAMETRES_NUTRITION).hasAuthority(APPROUVER)
                .requestMatchers(HttpMethod.POST, PHOTOS).hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, PHOTOS + "/*").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.DELETE, PHOTOS + "/*").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.POST, RECETTES).hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, RECETTE).hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.POST, RECETTE + "/versions").hasAuthority(PROPOSER)
                .requestMatchers(HttpMethod.PUT, RECETTE + "/brouillon").hasAuthority(PROPOSER)
                .requestMatchers(HttpMethod.POST, RECETTE + "/brouillon/activation").hasAuthority(APPROUVER);
    }
}
