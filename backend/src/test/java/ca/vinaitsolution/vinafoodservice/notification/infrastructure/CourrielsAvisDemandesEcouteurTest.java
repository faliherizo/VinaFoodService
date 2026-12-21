package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.LangueCourriel;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationMemoire;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement.CourrielsAvisDemandesEcouteur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.CourrielsAvisDemandes;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Résumés des avis d'alertes (VF-59, ADR 0186) : une notification non désignable par personne, dans sa langue. */
class CourrielsAvisDemandesEcouteurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final NotificationMemoire notifications = new NotificationMemoire();
    private final CourrielsAvisDemandesEcouteur ecouteur = new CourrielsAvisDemandesEcouteur(
            new AdresserNotificationGestionnaire(notifications, UUID::randomUUID, NotificationFabrique.horloge()));

    @Test
    void doitPreparerUnResumeParPersonneDansSaLangue() {
        // Act
        ecouteur.aviser(new CourrielsAvisDemandes(locataire, List.of(new CourrielsAvisDemandes.Envoi("chef@exemple.ca", "en-CA"),
                new CourrielsAvisDemandes.Envoi("gerant@exemple.ca", "fr-CA"))));

        // Assert
        List<Notification> preparees = notifications.enAttente(locataire, 10);
        assertThat(preparees).extracting(notification -> notification.identite().type().name()).containsOnly("AVIS_ALERTES");
        assertThat(preparees).extracting(notification -> notification.identite().destinataire().valeur() + "/"
                + notification.langue().map(LangueCourriel::etiquette).orElseThrow())
                .containsExactlyInAnyOrder("chef@exemple.ca/en-CA", "gerant@exemple.ca/fr-CA");
    }

    @Test
    void doitNeRienPreparerSansEnvoi() {
        // Act
        ecouteur.aviser(new CourrielsAvisDemandes(locataire, List.of()));

        // Assert
        assertThat(notifications.enAttente(locataire, 10)).isEmpty();
    }
}
