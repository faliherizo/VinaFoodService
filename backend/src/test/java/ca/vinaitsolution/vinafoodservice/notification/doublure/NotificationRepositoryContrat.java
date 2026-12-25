package ca.vinaitsolution.vinafoodservice.notification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.NotificationVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.LangueCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrat de la boîte d'envoi (CA-T), exécuté contre la doublure et contre Spring Data JPA (LSP, ADR 0009). */
public interface NotificationRepositoryContrat {

    NotificationRepository notifications();

    NotificationLecture lecture();

    @Test
    default void doitRendreLesNotificationsEnAttenteDuTenantLesPlusAnciennesDAbord() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Notification recente = NotificationFabrique.preparee(locataire, "recente@exemple.ca", MAINTENANT);
        Notification ancienne = NotificationFabrique.preparee(locataire, "ancienne@exemple.ca", MAINTENANT.minusSeconds(60));
        Notification expediee = NotificationFabrique.preparee(locataire, "expediee@exemple.ca", MAINTENANT.minusSeconds(120));
        List.of(recente, ancienne, expediee).forEach(notifications()::ajouter);
        expediee.envoyee(MAINTENANT);
        notifications().mettreAJour(expediee);
        notifications().ajouter(NotificationFabrique.preparee(new LocataireId(UUID.randomUUID()), "autre@exemple.ca", MAINTENANT));

        // Act
        List<Notification> enAttente = notifications().enAttente(locataire, 1);

        // Assert
        assertThat(enAttente).extracting(n -> n.identite().destinataire().valeur()).containsExactly("ancienne@exemple.ca");
        assertThat(notifications().enAttente(locataire, 10)).hasSize(2);
    }

    @Test
    default void doitListerLaBoiteDuTenantDeLaPlusRecenteALaPlusAncienne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Notification echouee = NotificationFabrique.preparee(locataire, "echouee@exemple.ca", MAINTENANT);
        notifications().ajouter(NotificationFabrique.preparee(locataire, "ancienne@exemple.ca", MAINTENANT.minusSeconds(60)));
        notifications().ajouter(echouee);
        echouee.abandonnee("canal-non-configure", MAINTENANT);
        notifications().mettreAJour(echouee);

        // Act
        Page<NotificationVue> page = lecture().lister(locataire, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.destinataire()).isEqualTo("echouee@exemple.ca");
            assertThat(vue.statut()).isEqualTo("ECHEC");
            assertThat(vue.tentatives()).isEqualTo(1);
            assertThat(vue.motif()).isEqualTo(Optional.of("canal-non-configure"));
            assertThat(vue.type()).isEqualTo("ALERTE_PORTEUR");
        });
        assertThat(lecture().lister(new LocataireId(UUID.randomUUID()), new Pagination(1, 10)).total()).isZero();
    }

    @Test
    default void doitGarderLaReferenceDeLObjetAnnonce() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferenceAvis bon = new ReferenceAvis(UUID.randomUUID(), 3);
        notifications().ajouter(NotificationFabrique.preparee(locataire, "fournisseur@exemple.ca", MAINTENANT).referencee(Optional.of(bon)));
        notifications().ajouter(NotificationFabrique.preparee(locataire, "autre@exemple.ca", MAINTENANT.plusSeconds(60)));

        // Act
        List<Notification> enAttente = notifications().enAttente(locataire, 10);

        // Assert
        assertThat(enAttente).extracting(Notification::reference).containsExactly(Optional.of(bon), Optional.empty());
    }

    @Test
    default void doitGarderLaLangueChoisieParLeDestinataire() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Notification unilingue = Notification.preparer(new Notification.Identite(new NotificationId(UUID.randomUUID()), locataire,
                TypeNotification.AVIS_ALERTES, new AdresseCourriel("chef@exemple.ca"), MAINTENANT), LangueCourriel.EN_CA);
        notifications().ajouter(unilingue);
        notifications().ajouter(NotificationFabrique.preparee(locataire, "bilingue@exemple.ca", MAINTENANT.plusSeconds(60)));
        unilingue.echouee("echec-passager", MAINTENANT);
        notifications().mettreAJour(unilingue);

        // Act
        List<Notification> enAttente = notifications().enAttente(locataire, 10);

        // Assert
        assertThat(enAttente).extracting(Notification::langue).containsExactly(Optional.of(LangueCourriel.EN_CA), Optional.empty());
    }
}
