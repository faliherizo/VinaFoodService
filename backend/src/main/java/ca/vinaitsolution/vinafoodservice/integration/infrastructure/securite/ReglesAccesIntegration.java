package ca.vinaitsolution.vinafoodservice.integration.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module integration (ADR 0007) : consulter la reprise des données (types, gabarits, lots,
 * rapports) et reprendre (déposer, appliquer, rejouer un lot) ; consulter les connecteurs fournisseurs et leur journal, les régler et
 * les exploiter (VF-28) ; lire les avis de livraison (lecture seule ou avis seuls). Reprendre et connecter sont des fonctions
 * administratives (ADR 0111) : le tenant peut y exiger le second facteur. La route entrante des avis est ouverte sans jeton mais
 * authentifiée par la signature du fournisseur (ADR 0158). Le connecteur financier (VF-27) suit les mêmes permissions : le consulter
 * avec ses correspondances, sa boîte d'envoi et ses chargements, ou le régler et l'exploiter. Toute autre route du module reste refusée
 * par défaut.
 */
@Component
public class ReglesAccesIntegration implements ReglesAcces {

    public static final String LIRE = PermissionIntegration.LIRE.code();
    public static final String REPRENDRE = PermissionIntegration.REPRENDRE.code();
    public static final String CONNECTER = PermissionIntegration.CONNECTER.code();
    public static final String LIRE_AVIS = PermissionIntegration.LIRE_AVIS.code();
    static final String REPRISES = "/api/v1/integration/reprises";
    static final String LOTS = REPRISES + "/lots";
    static final String RACINE = "/api/v1/integration";
    static final String CONNECTEUR = RACINE + "/fournisseurs/*/connecteur";
    static final String AVIS = RACINE + "/avis-livraison";
    static final String FINANCIER = RACINE + "/financier";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, REPRENDRE, CONNECTER, LIRE_AVIS);
    }

    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(REPRENDRE, CONNECTER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, REPRISES + "/types", REPRISES + "/types/*/gabarit", LOTS, LOTS + "/*",
                        LOTS + "/*/lignes", LOTS + "/*/rapport.csv").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, LOTS, LOTS + "/*/application").hasAuthority(REPRENDRE)
                .requestMatchers(HttpMethod.GET, RACINE + "/connecteurs", CONNECTEUR, RACINE + "/hotes-autorises", RACINE + "/protocoles",
                        RACINE + "/fournisseurs-connectables", RACINE + "/echanges", RACINE + "/envois-bons").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.PUT, CONNECTEUR, RACINE + "/hotes-autorises").hasAuthority(CONNECTER)
                .requestMatchers(HttpMethod.POST, CONNECTEUR + "/tirage", CONNECTEUR + "/test", RACINE + "/envois-bons/*/relance")
                .hasAuthority(CONNECTER)
                .requestMatchers(HttpMethod.GET, FINANCIER + "/connecteur", FINANCIER + "/protocoles", FINANCIER + "/correspondances",
                        FINANCIER + "/objets-internes", FINANCIER + "/envois", FINANCIER + "/chargements",
                        FINANCIER + "/chargements/*/rejets").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, FINANCIER + "/connecteur/profil").hasAuthority(CONNECTER)
                .requestMatchers(HttpMethod.PUT, FINANCIER + "/connecteur", FINANCIER + "/connecteur/profil", FINANCIER + "/correspondances")
                .hasAuthority(CONNECTER)
                .requestMatchers(HttpMethod.DELETE, FINANCIER + "/correspondances").hasAuthority(CONNECTER)
                .requestMatchers(HttpMethod.POST, FINANCIER + "/connecteur/test", FINANCIER + "/chargements", FINANCIER + "/envois/*/relance")
                .hasAuthority(CONNECTER)
                .requestMatchers(HttpMethod.GET, AVIS, AVIS + "/*").hasAnyAuthority(LIRE, LIRE_AVIS)
                .requestMatchers(HttpMethod.POST, AVIS).permitAll();
    }
}
