package ca.vinaitsolution.vinafoodservice.notification.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.DefinirDestinatairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.ExpedierNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinafoodservice.notification.application.port.RedactionNotification;
import ca.vinaitsolution.vinafoodservice.notification.application.port.SuiviAvisAdresses;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.gestionnaire.LireDestinatairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.gestionnaire.ListerNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationNotification {

    @Bean
    DefinirDestinatairesGestionnaire definirDestinatairesGestionnaire(DestinatairesRepository destinataires) {
        return new DefinirDestinatairesGestionnaire(destinataires);
    }

    @Bean
    PreparerNotificationsGestionnaire preparerNotificationsGestionnaire(DestinatairesRepository destinataires,
                                                                        NotificationRepository notifications, GenerateurIdentifiant generateur,
                                                                        Horloge horloge) {
        return new PreparerNotificationsGestionnaire(destinataires, notifications, generateur, horloge);
    }

    @Bean
    AdresserNotificationGestionnaire adresserNotificationGestionnaire(NotificationRepository notifications, GenerateurIdentifiant generateur,
                                                                      Horloge horloge) {
        return new AdresserNotificationGestionnaire(notifications, generateur, horloge);
    }

    @Bean
    ExpedierNotificationsGestionnaire expedierNotificationsGestionnaire(NotificationRepository notifications, RedactionNotification redaction,
                                                                        ExpediteurCourriel expediteur,
                                                                        ExpedierNotificationsGestionnaire.Services services) {
        return new ExpedierNotificationsGestionnaire(notifications, redaction, expediteur, services);
    }

    @Bean
    ExpedierNotificationsGestionnaire.Services servicesExpedition(Horloge horloge, SuiviAvisAdresses suivi) {
        return new ExpedierNotificationsGestionnaire.Services(horloge, suivi);
    }

    @Bean
    LireDestinatairesGestionnaire lireDestinatairesGestionnaire(DestinatairesRepository destinataires) {
        return new LireDestinatairesGestionnaire(destinataires);
    }

    @Bean
    ListerNotificationsGestionnaire listerNotificationsGestionnaire(NotificationLecture lecture) {
        return new ListerNotificationsGestionnaire(lecture);
    }
}
