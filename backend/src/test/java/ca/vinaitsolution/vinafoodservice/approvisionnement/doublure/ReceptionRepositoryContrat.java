package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReceptionCommande;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des ports des réceptions, exécuté contre la doublure et contre PostgreSQL (LSP) : relue telle qu'ajoutée dans son tenant
 * seulement, constats en ajout seul dont le dernier fait foi, écriture sur la version lue, attestation figée avec sa demande de
 * remboursement et ses retours, états d'une page de commandes.
 */
public interface ReceptionRepositoryContrat {

    ReceptionRepository receptions();

    ReceptionLecture lecture();

    CommandeRepository commandes();

    CommandeFabrique fabrique();

    /** Commande envoyée, enregistrée (la réception y est rattachée). */
    default CommandeFournisseur envoyee(LocataireId locataire) {
        CommandeFournisseur commande = fabrique().commande(locataire);
        commandes().ajouter(commande);
        commande.soumettre(new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF, ReceptionFabrique.ENVOYEE));
        commandes().enregistrer(commande, VersionAgregat.INITIALE);
        commande.valider(new Modification(new VersionAgregat(1), CommandeFabrique.CONSEILLER, ReceptionFabrique.ENVOYEE));
        commandes().enregistrer(commande, new VersionAgregat(1));
        return commande;
    }

    default Reception commencee(LocataireId locataire) {
        Reception reception = new ReceptionFabrique().commencer(envoyee(locataire));
        receptions().ajouter(reception);
        return reception;
    }

    @Test
    default void doitRelireLaReceptionTelleQuAjoutee() {
        // Arrange
        Reception reception = new ReceptionFabrique().commencer(envoyee(new LocataireId(UUID.randomUUID())));

        // Act
        receptions().ajouter(reception);

        // Assert
        assertThat(receptions().charger(reception.locataire(), reception.entete().origine().commande())).get().usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(reception);
    }

    @Test
    default void doitTaireLaReceptionDUnAutreTenant() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        Optional<Reception> relue = receptions().charger(autre, reception.entete().origine().commande());

        // Assert
        assertThat(relue).isEmpty();
        assertThat(lecture().reception(autre, reception.entete().origine().commande())).isEmpty();
        assertThat(lecture().etats(autre, Set.of(reception.entete().origine().commande()))).isEmpty();
    }

    @Test
    default void doitGarderLeDernierConstatDeChaqueArticle() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.nonConforme("2", "1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.substitue("1", "24.5"), ReceptionFabrique.par(2));

        // Act
        receptions().enregistrer(reception, VersionAgregat.INITIALE);

        // Assert
        Reception relue = receptions().charger(reception.locataire(), reception.entete().origine().commande()).orElseThrow();
        assertThat(relue.suivi()).usingRecursiveComparison().ignoringCollectionOrder()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class).isEqualTo(reception.suivi());
        assertThat(relue.nouveauxConstats()).isEmpty();
    }

    @Test
    default void doitRefuserUnEnregistrementSurUneVersionPerimee() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        receptions().enregistrer(reception, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> receptions().enregistrer(reception, VersionAgregat.INITIALE));
    }

    @Test
    default void doitLireLAttestationEtSaDemandeDeRemboursement() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2));
        receptions().enregistrer(reception, VersionAgregat.INITIALE);

        // Act
        ReceptionVue vue = lecture().reception(reception.locataire(), reception.entete().origine().commande()).orElseThrow();

        // Assert
        assertThat(vue.suivi().etat()).isEqualTo(EtatReception.ATTESTEE);
        assertThat(vue.suivi().version()).isEqualTo(3);
        assertThat(vue.suivi().attestee()).isEqualTo(reception.suivi().attestee());
        assertThat(vue.bon().numero()).isEqualTo("BL-1");
        assertThat(vue.bon().livreLe()).isEqualTo(ReceptionFabrique.LIVRAISON);
        ReceptionVue.RemboursementVue demande = vue.remboursement().orElseThrow();
        assertThat(demande.numero()).startsWith("R-2026-");
        assertThat(demande.montant()).isEqualByComparingTo("89.50");
        assertThat(demande.emiseLe()).isEqualTo(ReceptionFabrique.RECUE);
        assertThat(demande.retours()).singleElement().satisfies(retour -> {
            assertThat(retour.denree()).isEqualTo(CommandeFabrique.POULET);
            assertThat(retour.retour().motif()).isEqualTo(ReceptionFabrique.QUALITE);
            assertThat(retour.prix()).isEqualByComparingTo("89.50");
        });
        assertThat(vue.constats()).hasSize(2);
    }

    @Test
    default void doitLireUneReceptionSansDemandeQuandToutEstGarde() {
        // Arrange
        Reception reception = commencee(new LocataireId(UUID.randomUUID()));
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(0));
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.conforme("1"), ReceptionFabrique.par(1));
        reception.attester(ReceptionFabrique.par(2));
        receptions().enregistrer(reception, VersionAgregat.INITIALE);

        // Act
        ReceptionVue vue = lecture().reception(reception.locataire(), reception.entete().origine().commande()).orElseThrow();

        // Assert
        assertThat(vue.remboursement()).isEmpty();
        assertThat(vue.constats()).allSatisfy(constat -> assertThat(constat.constat().peremption()).isPresent());
    }

    @Test
    default void doitDonnerLEtatDesReceptionsDUnePage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Reception reception = commencee(locataire);
        CommandeId sansReception = envoyee(locataire).id();
        CommandeId recue = reception.entete().origine().commande();

        // Act
        Map<CommandeId, EtatReceptionCommande> etats = lecture().etats(locataire, Set.of(recue, sansReception));

        // Assert
        assertThat(etats).containsExactly(Map.entry(recue, EtatReceptionCommande.EN_COURS));
    }

    @Test
    default void doitNeRienLirePourAucuneCommande() {
        // Act
        Map<CommandeId, EtatReceptionCommande> etats = lecture().etats(new LocataireId(UUID.randomUUID()), Set.of());

        // Assert
        assertThat(etats).isEmpty();
    }

    @Test
    default void doitTaireUneReceptionInconnue() {
        // Act
        Optional<ReceptionVue> vue = lecture().reception(new LocataireId(UUID.randomUUID()), new CommandeId(UUID.randomUUID()));

        // Assert
        assertThat(vue).isEmpty();
    }
}
