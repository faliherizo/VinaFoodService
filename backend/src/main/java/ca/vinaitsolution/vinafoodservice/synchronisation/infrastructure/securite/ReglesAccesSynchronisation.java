package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.PermissionSynchronisation;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Routes de la synchronisation de la tablette : téléchargement des données d'un site et rejeu d'un lot de saisies (VF-15) ; durée de
 * vie hors ligne du tenant, fonction administrative (VF-40). Chaque saisie est en outre soumise à la permission et à la portée de son
 * module cible.
 */
@Component
public class ReglesAccesSynchronisation implements ReglesAcces {

    public static final String SYNCHRONISER = PermissionSynchronisation.SYNCHRONISER.code();
    public static final String PARAMETRER = PermissionSynchronisation.PARAMETRER.code();
    static final String RACINE = "/api/v1/synchronisation";

    @Override
    public Set<String> permissions() {
        return Set.of(SYNCHRONISER, PARAMETRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : durée de vie hors ligne du tenant. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/sites", RACINE + "/sites/*/paquet").hasAuthority(SYNCHRONISER)
                .requestMatchers(HttpMethod.POST, RACINE + "/lots").hasAuthority(SYNCHRONISER)
                .requestMatchers(HttpMethod.GET, RACINE + "/parametres").hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.PUT, RACINE + "/parametres").hasAuthority(PARAMETRER);
    }
}
