package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.AvenantEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeRenvoye;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.CommandeAnnulee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.AvisEnEchecVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationMemoire;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.approvisionnement.adaptateur.SuiviAvisAdressesAdaptateur;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement.BonDeCommandeEmisEcouteur;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Avis aux fournisseurs des bons, avenants, renvois et annulations (VF-92, EF-37 ; ADR 0206) : l'avis d'un bon ou d'un avenant
 * référence la commande, celui d'une annulation non ; l'échec définitif d'un avis de bon est signalé à l'approvisionnement.
 */
class AvisCommandesEcouteurTest {

    private static final String ADRESSE = "commandes@fournisseur-fictif.example";

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID commande = UUID.randomUUID();
    private final NotificationMemoire notifications = new NotificationMemoire();
    private final BonDeCommandeEmisEcouteur ecouteur = new BonDeCommandeEmisEcouteur(new AdresserNotificationGestionnaire(notifications,
            UUID::randomUUID, NotificationFabrique.horloge()));

    private List<Notification> preparees() {
        return notifications.enAttente(locataire, 10);
    }

    @Test
    void doitAviserLeBonEnReferencantLaCommande() {
        // Act
        ecouteur.aviser(new BonDeCommandeEmis(locataire, commande, Optional.of(ADRESSE)));

        // Assert
        assertThat(preparees()).singleElement().satisfies(avis -> {
            assertThat(avis.identite().type().name()).isEqualTo("BON_DE_COMMANDE");
            assertThat(avis.reference()).contains(new ReferenceAvis(commande, 0));
        });
    }

    @Test
    void doitAviserLAvenant() {
        // Act
        ecouteur.aviser(new AvenantEmis(locataire, commande, UUID.randomUUID(), 1, Optional.of(ADRESSE)));

        // Assert
        assertThat(preparees()).singleElement().satisfies(avis -> {
            assertThat(avis.identite().type().name()).isEqualTo("AVENANT_DE_COMMANDE");
            assertThat(avis.reference()).contains(new ReferenceAvis(commande, 1));
        });
    }

    @Test
    void doitRenvoyerLAvisDeLAvenantEnVigueur() {
        // Act
        ecouteur.aviser(new BonDeCommandeRenvoye(locataire, commande, 2, Optional.of(ADRESSE), false));

        // Assert
        assertThat(preparees()).singleElement().satisfies(avis -> {
            assertThat(avis.identite().type().name()).isEqualTo("AVENANT_DE_COMMANDE");
            assertThat(avis.reference()).contains(new ReferenceAvis(commande, 2));
        });
    }

    @Test
    void doitRenvoyerLAvisDuBonDOrigine() {
        // Act
        ecouteur.aviser(new BonDeCommandeRenvoye(locataire, commande, 0, Optional.of(ADRESSE), true));

        // Assert
        assertThat(preparees()).extracting(avis -> avis.identite().type().name()).containsExactly("BON_DE_COMMANDE");
    }

    @Test
    void doitAviserLAnnulationSansReference() {
        // Act
        ecouteur.aviser(new CommandeAnnulee(locataire, commande, UUID.randomUUID(), Optional.of(ADRESSE)));

        // Assert
        assertThat(preparees()).singleElement().satisfies(avis -> {
            assertThat(avis.identite().type().name()).isEqualTo("COMMANDE_ANNULEE");
            assertThat(avis.reference()).isEmpty();
        });
    }

    @Test
    void doitNeRienAviserDeLAnnulationSansAdresse() {
        // Act
        ecouteur.aviser(new CommandeAnnulee(locataire, commande, UUID.randomUUID(), Optional.empty()));

        // Assert
        assertThat(preparees()).isEmpty();
    }

    @Test
    void doitNeRienAviserDeLAvenantSansAdresse() {
        // Act
        ecouteur.aviser(new AvenantEmis(locataire, commande, UUID.randomUUID(), 1, Optional.empty()));

        // Assert
        assertThat(preparees()).isEmpty();
    }

    @Test
    void doitSignalerLEchecDUnAvisDeBonAuCanalCourriel() {
        // Arrange
        List<SortEnvoiVue> sorts = new ArrayList<>();
        SuiviAvisAdressesAdaptateur suivi = new SuiviAvisAdressesAdaptateur((tenant, sort) -> sorts.add(sort));

        // Act
        suivi.echec(locataire, new AvisEnEchecVue("AVENANT_DE_COMMANDE", commande, 3, NotificationFabrique.MAINTENANT));

        // Assert
        assertThat(sorts).containsExactly(new SortEnvoiVue(commande, SortEnvoiVue.COURRIEL, 3, NotificationFabrique.MAINTENANT));
    }

    @Test
    void doitIgnorerLEchecDUnAvisQuiNAnnoncePasDeBon() {
        // Arrange
        List<SortEnvoiVue> sorts = new ArrayList<>();
        SuiviAvisAdressesAdaptateur suivi = new SuiviAvisAdressesAdaptateur((tenant, sort) -> sorts.add(sort));

        // Act
        suivi.echec(locataire, new AvisEnEchecVue("COMMANDE_ANNULEE", commande, 0, NotificationFabrique.MAINTENANT));

        // Assert
        assertThat(sorts).isEmpty();
    }
}
