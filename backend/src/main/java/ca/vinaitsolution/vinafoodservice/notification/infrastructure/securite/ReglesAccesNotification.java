package ca.vinaitsolution.vinafoodservice.notification.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.PermissionNotification;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission des notifications (MT-08 a) : désigner les destinataires, consulter la boîte d'envoi. */
@Component
public class ReglesAccesNotification implements ReglesAcces {

    public static final String ADMINISTRER = PermissionNotification.ADMINISTRER.code();

    @Override
    public Set<String> permissions() {
        return Set.of(ADMINISTRER);
    }

    /** Fonctions administratives (ENF-10, ADR 0111) : administration des notifications. */
    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(ADMINISTRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/api/v1/notifications", "/api/v1/notifications/destinataires").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, "/api/v1/notifications/destinataires").hasAuthority(ADMINISTRER);
    }
}
