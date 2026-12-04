package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Console plateforme (ADR 0011) : permissions {@code plateforme.*}, accordées aux seuls jetons de portée plateforme. Côté tenant,
 * une seule permission : lire l'historique de ses licences (ENF-16, ADR 0114), fonction administrative (ENF-10).
 */
@Component
public class ReglesAccesLocataire implements ReglesAcces {

    public static final String LIRE = "plateforme.locataires.lire";
    public static final String ADMINISTRER = "plateforme.locataires.administrer";
    public static final String DETRUIRE = "plateforme.locataires.detruire";
    public static final String LIRE_OFFRES = "plateforme.offres.lire";
    public static final String ADMINISTRER_OFFRES = "plateforme.offres.administrer";
    static final String LOCATAIRES = "/api/v1/plateforme/locataires";
    static final String OFFRES = "/api/v1/plateforme/offres";
    static final String MODULES = "/api/v1/plateforme/modules";
    public static final String LIRE_FACTURATION = "plateforme.facturation.lire";
    public static final String ADMINISTRER_FACTURATION = "plateforme.facturation.administrer";
    /** Lecture publique d'une organisation par son code : on s'y connecte (MT-12, règle 7). */
    static final String ORGANISATIONS = "/api/v1/connexion/organisations";
    static final String TAXES = "/api/v1/plateforme/taxes";
    static final String PREFACTURES = "/api/v1/plateforme/prefactures";
    public static final String LIRE_LICENCES = "licences.lire";
    static final String RELEVES_LICENCES = "/api/v1/licences/releves";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE_LICENCES);
    }

    /** Fonction administrative (ENF-10, ADR 0111) : l'usage des licences relève de l'administration du contrat. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(LIRE_LICENCES);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, LOCATAIRES, LOCATAIRES + "/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, LOCATAIRES, LOCATAIRES + "/*/suspension", LOCATAIRES + "/*/reactivation")
                .hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, LOCATAIRES + "/*/destruction", LOCATAIRES + "/*/modules").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, LOCATAIRES + "/*/modules").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, LOCATAIRES + "/*/abonnement").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, LOCATAIRES + "/*/abonnement").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, LOCATAIRES + "/*/fournisseur-identite", LOCATAIRES + "/*/licences/releves")
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, RELEVES_LICENCES).hasAuthority(LIRE_LICENCES)
                .requestMatchers(HttpMethod.POST, LOCATAIRES + "/*/fournisseur-identite").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, ORGANISATIONS, ORGANISATIONS + "/*").permitAll()
                .requestMatchers(HttpMethod.GET, OFFRES, MODULES).hasAuthority(LIRE_OFFRES)
                .requestMatchers(HttpMethod.POST, OFFRES).hasAuthority(ADMINISTRER_OFFRES)
                .requestMatchers(HttpMethod.POST, OFFRES + "/*").hasAuthority(ADMINISTRER_OFFRES)
                .requestMatchers(HttpMethod.POST, OFFRES + "/*/tarif", TAXES, TAXES + "/*", PREFACTURES + "/calcul",
                        PREFACTURES + "/*/validation").hasAuthority(ADMINISTRER_FACTURATION)
                .requestMatchers(HttpMethod.GET, TAXES, PREFACTURES, PREFACTURES + "/export").hasAuthority(LIRE_FACTURATION)
                .requestMatchers(HttpMethod.POST, LOCATAIRES + "/*/destruction", LOCATAIRES + "/*/destruction/approbation")
                .hasAuthority(DETRUIRE);
    }
}
