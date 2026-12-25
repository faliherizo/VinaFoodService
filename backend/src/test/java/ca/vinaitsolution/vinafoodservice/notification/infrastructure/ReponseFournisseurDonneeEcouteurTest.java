package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import ca.vinaitsolution.vinafoodservice.notification.doublure.DestinatairesMemoire;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationMemoire;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.evenement.ReponseFournisseurDonneeEcouteur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** VF-46 (ADR 0174) : la réponse du fournisseur par le portail avise les destinataires désignés ; une consignation n'avise personne. */
class ReponseFournisseurDonneeEcouteurTest {

    private static final Instant LE = Instant.parse("2026-12-19T15:00:00Z");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final NotificationMemoire notifications = new NotificationMemoire();
    private final ReponseFournisseurDonneeEcouteur ecouteur;

    ReponseFournisseurDonneeEcouteurTest() {
        DestinatairesMemoire destinataires = new DestinatairesMemoire();
        destinataires.enregistrer(new Destinataires(locataire, Map.of(TypeNotification.REPONSE_FOURNISSEUR,
                Set.of(new AdresseCourriel("achats@exemple.ca")))));
        ecouteur = new ReponseFournisseurDonneeEcouteur(new PreparerNotificationsGestionnaire(destinataires, notifications, UUID::randomUUID,
                new HorlogeReglable(LE)));
    }

    private ReponseFournisseurDonnee reponse(String canal) {
        return new ReponseFournisseurDonnee(locataire, UUID.randomUUID(), "CR-2026-0001", canal, LE, new ReponseFournisseurDonnee.Ecart(
                UUID.randomUUID(), true, BigDecimal.ZERO, "CAD", LE));
    }

    @Test
    void doitPreparerUnAvisDesigneQuandLeFournisseurRepondParLePortail() {
        // Act
        ecouteur.preparer(reponse("PORTAIL_FOURNISSEUR"));

        // Assert
        assertThat(notifications.enAttente(locataire, 10)).singleElement().satisfies(avis -> {
            assertThat(avis.identite().type()).isEqualTo(TypeNotification.REPONSE_FOURNISSEUR);
            assertThat(avis.identite().destinataire()).isEqualTo(new AdresseCourriel("achats@exemple.ca"));
        });
        assertThat(TypeNotification.REPONSE_FOURNISSEUR.estDesignable()).isTrue();
        assertThat(TypeNotification.REPONSE_FOURNISSEUR.chemin()).isEqualTo("/finances/prix-factures");
    }

    @Test
    void doitNAviserPersonneDUneReponseConsigneeParLAcheteur() {
        // Act
        ecouteur.preparer(reponse("CONSIGNEE"));

        // Assert
        assertThat(notifications.enAttente(locataire, 10)).extracting(Notification::identite).isEmpty();
    }
}
