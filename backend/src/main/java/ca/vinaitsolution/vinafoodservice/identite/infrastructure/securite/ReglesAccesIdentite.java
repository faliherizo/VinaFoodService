package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import java.util.function.Supplier;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.authorization.AuthorizationDecision;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ResoudrePermissionsGestionnaire;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module identite (MT-07). */
@Component
public class ReglesAccesIdentite implements ReglesAcces {

    public static final String LIRE = ResoudrePermissionsGestionnaire.LIRE;
    public static final String ADMINISTRER = ResoudrePermissionsGestionnaire.ADMINISTRER;
    static final String CONNEXION = "/api/v1/connexion";
    static final String ACCES = "/api/v1/acces";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ADMINISTRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : l'administration des accès, lecture comprise : qui lit les rôles et les comptes prépare leur modification. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(LIRE, ADMINISTRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, ACCES + "/roles", ACCES + "/permissions", ACCES + "/utilisateurs",
                        ACCES + "/utilisateurs/*/attributions", ACCES + "/utilisateurs/*/identites", ACCES + "/utilisateurs/*/organisation")
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.PUT, ACCES + "/utilisateurs/*/organisation").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.DELETE, ACCES + "/utilisateurs/*/organisation").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, CONNEXION + "/compte").authenticated()
                .requestMatchers(HttpMethod.GET, CONNEXION + "/session").access(ReglesAccesIdentite::sessionDeTenant)
                .requestMatchers(HttpMethod.GET, ACCES + "/session", ACCES + "/connexion-locale").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, ACCES + "/scim", ACCES + "/groupes-provisionnes", ACCES + "/protection-administration")
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, ACCES + "/scim/jeton").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.DELETE, ACCES + "/scim/jeton").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, ACCES + "/groupes-provisionnes/*/roles", ACCES + "/protection-administration")
                .hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, ACCES + "/session", ACCES + "/connexion-locale",
                        ACCES + "/utilisateurs/*/compte-local").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, CONNEXION + "/invitation").authenticated()
                .requestMatchers(HttpMethod.POST, ACCES + "/roles", ACCES + "/utilisateurs",
                        ACCES + "/utilisateurs/*/desactivation", ACCES + "/utilisateurs/*/reactivation",
                        ACCES + "/utilisateurs/*/attributions", ACCES + "/utilisateurs/*/attributions/*/retrait",
                        ACCES + "/utilisateurs/*/identites", ACCES + "/utilisateurs/*/identites/*/retrait",
                        ACCES + "/utilisateurs/*/invitation")
                .hasAuthority(ADMINISTRER);
    }

    /** Délai d'inactivité (ST-25) : toute session d'un tenant le lit ; une session de la console de l'éditeur n'a pas de tenant (403). */
    static AuthorizationDecision sessionDeTenant(Supplier<? extends Authentication> authentification, RequestAuthorizationContext contexte) {
        boolean estTenant = authentification.get() instanceof JwtAuthenticationToken jeton
                && jeton.getToken().hasClaim(RevendicationsJeton.LOCATAIRE);
        return new AuthorizationDecision(estTenant);
    }
}
