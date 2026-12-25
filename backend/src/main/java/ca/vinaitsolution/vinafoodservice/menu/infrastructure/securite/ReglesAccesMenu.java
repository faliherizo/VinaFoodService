package ca.vinaitsolution.vinafoodservice.menu.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module menu (ADR 0007). */
@Component
public class ReglesAccesMenu implements ReglesAcces {

    public static final String LIRE = PermissionMenu.LIRE.code();
    public static final String ECRIRE = PermissionMenu.ECRIRE.code();
    public static final String VALIDER = PermissionMenu.VALIDER.code();
    public static final String CONFIGURER = PermissionMenu.CONFIGURER.code();
    public static final String CONSULTER_JOUR = PermissionMenu.CONSULTER_JOUR.code();
    static final String MENU = "/api/v1/menu";
    static final String CYCLES = MENU + "/cycles";
    static final String CYCLE = CYCLES + "/*";
    static final String EXCEPTION = CYCLE + "/exceptions/*";
    static final String SIMULATIONS = CYCLE + "/simulations";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE, VALIDER, CONFIGURER, CONSULTER_JOUR);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, CYCLES, CYCLE, CYCLE + "/calendrier", MENU + "/calage",
                        MENU + "/journees-thematiques", MENU + "/references", MENU + "/strategies", MENU + "/regles", MENU + "/mets",
                        MENU + "/mets/variantes", MENU + "/parametres-cout",
                        CYCLE + "/modifications", CYCLE + "/controles", CYCLE + "/popularites", CYCLE + "/recommandations",
                        CYCLE + "/recommandations/decisions", MENU + "/reemplois", SIMULATIONS, SIMULATIONS + "/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, SIMULATIONS + "/calcul").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, MENU + "/menu-du-jour").hasAuthority(CONSULTER_JOUR)
                .requestMatchers(HttpMethod.GET, CYCLE + "/cout-previsionnel").hasAuthority(CoutsPublies.PERMISSION_LECTURE)
                .requestMatchers(HttpMethod.POST, CYCLES, CYCLE + "/soumission", CYCLE + "/recommandations/decisions", SIMULATIONS,
                        SIMULATIONS + "/*/application", CYCLE + "/nouvelle-version").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, EXCEPTION, CYCLE + "/repas").hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.DELETE, EXCEPTION).hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.POST, CYCLE + "/approbation", CYCLE + "/retour").hasAuthority(VALIDER)
                .requestMatchers(HttpMethod.POST, MENU + "/regles").hasAuthority(CONFIGURER)
                .requestMatchers(HttpMethod.PUT, MENU + "/regles/*", MENU + "/mets/*/familles", MENU + "/parametres-cout")
                .hasAuthority(CONFIGURER);
    }
}
