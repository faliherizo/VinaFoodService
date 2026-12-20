package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.PermissionConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module configuration (MT-06 a) : la session est ouverte à tout utilisateur authentifié du tenant
 * (elle ne rend que ce qui le concerne) ; composer le tableau de bord (par défaut et par profil, VF-52) et définir les formulaires exigent {@code configuration.administrer}, publier un formulaire
 * {@code configuration.formulaire.publier} (MT-06 b).
 */
@Component
public class ReglesAccesConfiguration implements ReglesAcces {

    public static final String ADMINISTRER = PermissionConfiguration.ADMINISTRER.code();
    public static final String PUBLIER = PermissionConfiguration.PUBLIER_FORMULAIRE.code();
    static final String RACINE = "/api/v1/configuration";

    @Override
    public Set<String> permissions() {
        return Set.of(ADMINISTRER, PUBLIER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : paramétrage du tenant et publication des formulaires. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(ADMINISTRER, PUBLIER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/session", RACINE + "/aides/*").authenticated()
                .requestMatchers(HttpMethod.GET, RACINE + "/aides").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, RACINE + "/aides/*", RACINE + "/aides/*/retrait").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, RACINE + "/tableau-de-bord").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, RACINE + "/tableau-de-bord").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, RACINE + "/tableau-de-bord/profils", RACINE + "/tableau-de-bord/profils/*/retrait")
                .hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, RACINE + "/tableau-de-bord/profils/*").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, RACINE + "/formulaires").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, RACINE + "/formulaires", RACINE + "/formulaires/*/brouillon").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, RACINE + "/formulaires/*/publication").hasAuthority(PUBLIER);
    }
}
