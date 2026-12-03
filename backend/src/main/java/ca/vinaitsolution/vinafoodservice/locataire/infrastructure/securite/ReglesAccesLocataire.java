package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

/** Console plateforme (ADR 0011) : permissions {@code plateforme.*}, accordées aux seuls jetons de portée plateforme. */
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
                .requestMatchers(HttpMethod.GET, LOCATAIRES + "/*/fournisseur-identite").hasAuthority(LIRE)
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
