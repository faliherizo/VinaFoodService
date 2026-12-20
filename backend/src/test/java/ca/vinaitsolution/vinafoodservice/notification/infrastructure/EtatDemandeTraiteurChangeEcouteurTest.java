package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.NotificationVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationMemoire;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement.EtatDemandeTraiteurChangeEcouteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.EtatDemandeTraiteurChange;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Avis au résident (VF-43, ADR 0171) : une notification non désignable vers l'adresse consentie, aucune sans adresse. */
class EtatDemandeTraiteurChangeEcouteurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final NotificationMemoire notifications = new NotificationMemoire();
    private final EtatDemandeTraiteurChangeEcouteur ecouteur = new EtatDemandeTraiteurChangeEcouteur(
            new AdresserNotificationGestionnaire(notifications, UUID::randomUUID, NotificationFabrique.horloge()));

    @Test
    void doitPreparerLAvisVersLAdresseConsentie() {
        // Act
        ecouteur.aviser(new EtatDemandeTraiteurChange(locataire, UUID.randomUUID(), "REFUSEE", Optional.of("resident@exemple.ca")));

        // Assert
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.type()).isEqualTo("DEMANDE_TRAITEUR");
            assertThat(vue.destinataire()).isEqualTo("resident@exemple.ca");
        });
        assertThat(TypeNotification.DEMANDE_TRAITEUR.estDesignable()).isFalse();
        assertThat(TypeNotification.DEMANDE_TRAITEUR.chemin()).isEqualTo("/resident/traiteur");
    }

    @Test
    void doitNeRienPreparerSansAdresse() {
        // Act
        ecouteur.aviser(new EtatDemandeTraiteurChange(locataire, UUID.randomUUID(), "ACCEPTEE", Optional.empty()));

        // Assert
        assertThat(lister()).isEmpty();
    }

    private List<NotificationVue> lister() {
        return notifications.lister(locataire, new Pagination(1, 20)).elements();
    }
}
