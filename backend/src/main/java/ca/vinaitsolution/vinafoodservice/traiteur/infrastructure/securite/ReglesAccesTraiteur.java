package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du service de traiteur (ADR 0007) : le résident demande et ne voit que ses demandes, le chef examine
 * celles des sites de sa portée (ADR 0101), le gérant et le conseiller les lisent, l'administration paramètre le délai minimal et
 * l'imputation des services servis (ADR 0176).
 */
@Component
public class ReglesAccesTraiteur implements ReglesAcces {

    public static final String DEMANDER = PermissionTraiteur.DEMANDER.code();
    public static final String LIRE = PermissionTraiteur.LIRE.code();
    public static final String EXAMINER = PermissionTraiteur.EXAMINER.code();
    public static final String PARAMETRER = PermissionTraiteur.PARAMETRER.code();
    static final String RACINE = "/api/v1/traiteur";
    static final String DEMANDES = RACINE + "/demandes";
    static final String PARAMETRES = RACINE + "/parametres";
    /** Catégorie budgétaire et forfaits du traiteur (VF-48, ADR 0176). */
    static final String IMPUTATION = PARAMETRES + "/imputation";

    @Override
    public Set<String> permissions() {
        return Set.of(DEMANDER, LIRE, EXAMINER, PARAMETRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : paramètres du service de traiteur du tenant, imputation comprise. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/references").hasAnyAuthority(DEMANDER, LIRE)
                .requestMatchers(HttpMethod.GET, RACINE + "/mes-demandes").hasAuthority(DEMANDER)
                .requestMatchers(HttpMethod.POST, DEMANDES, DEMANDES + "/*/annulation").hasAuthority(DEMANDER)
                .requestMatchers(HttpMethod.PUT, DEMANDES + "/*").hasAuthority(DEMANDER)
                .requestMatchers(HttpMethod.DELETE, DEMANDES + "/*/avis-courriel").hasAuthority(DEMANDER)
                .requestMatchers(HttpMethod.GET, DEMANDES, DEMANDES + "/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, DEMANDES + "/*/decisions", DEMANDES + "/*/service", RACINE + "/estimations")
                .hasAuthority(EXAMINER)
                .requestMatchers(HttpMethod.GET, RACINE + "/mets", RACINE + "/denrees").hasAuthority(EXAMINER)
                .requestMatchers(HttpMethod.GET, PARAMETRES, IMPUTATION).hasAnyAuthority(LIRE, PARAMETRER)
                .requestMatchers(HttpMethod.PUT, PARAMETRES, IMPUTATION).hasAuthority(PARAMETRER);
    }
}
