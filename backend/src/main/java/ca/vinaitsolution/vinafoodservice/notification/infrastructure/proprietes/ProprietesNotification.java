package ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Notifications courriel (MT-08 a) : adresse publique de l'application (vide = liens relatifs), expéditeur, expédition planifiée et
 * sa cadence. Le serveur SMTP relève de {@code spring.mail.*}.
 */
@ConfigurationProperties("vinafood.notification")
public record ProprietesNotification(String adresseApplication, String expediteur, boolean expeditionActive, Duration intervalle) {

    public ProprietesNotification {
        adresseApplication = adresseApplication == null ? "" : adresseApplication.strip().replaceAll("/+$", "");
        expediteur = expediteur == null ? "" : expediteur.strip();
        intervalle = intervalle == null ? Duration.ofMinutes(1) : intervalle;
    }
}
