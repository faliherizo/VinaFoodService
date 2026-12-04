package ca.vinaitsolution.vinafoodservice.menu.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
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
    static final String MENU = "/api/v1/menu";
    static final String CYCLES = MENU + "/cycles";
    static final String EXCEPTION = CYCLES + "/*/exceptions/*";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, CYCLES, CYCLES + "/*", CYCLES + "/*/calendrier", MENU + "/calage",
                        MENU + "/journees-thematiques").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, CYCLES).hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.PUT, EXCEPTION).hasAuthority(ECRIRE)
                .requestMatchers(HttpMethod.DELETE, EXCEPTION).hasAuthority(ECRIRE);
    }
}
