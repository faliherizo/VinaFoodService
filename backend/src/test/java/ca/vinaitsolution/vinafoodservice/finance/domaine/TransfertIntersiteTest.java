package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ChargeInterne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ApprobationParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SortieLigne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CONSEILLER;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.GERANT;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.ligne;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.modification;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Cycle d'un transfert intersite : envoi, approbation ou refus, expédition, réception et charge interne (VF-23, EF-54, ADR 0134). */
class TransfertIntersiteTest {

    private final LocataireId locataire = FinanceFabrique.locataire();
    private final Itineraire itineraire = FinanceFabrique.itineraire();

    @Test
    void doitMettreEnTransitUnEnvoiSousLeSeuil() {
        // Act
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, FinanceFabrique.seuil("509"),
                List.of(ligne(1, "5", "1.80"), ligne(2, "10", "50")));

        // Assert
        assertThat(transfert.etat()).isEqualTo(EtatTransfert.EN_TRANSIT);
        assertThat(transfert.estAExpedier()).isTrue();
        assertThat(transfert.valeur()).isEqualByComparingTo("509.00");
        assertThat(transfert.revision().version().numero()).isZero();
        assertThat(transfert.envoi().par()).isEqualTo(CHEF);
        assertThat(transfert.suivi().decision()).isEqualTo(TransfertIntersite.Decision.AUCUNE);
        assertThat(transfert.locataire()).isEqualTo(locataire);
        assertThat(transfert.entete().itineraire()).isEqualTo(itineraire);
    }

    @Test
    void doitSoumettreALApprobationUnEnvoiAuDelaDuSeuil() {
        // Act
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, FinanceFabrique.seuil("8.99"),
                List.of(ligne(1, "5", "1.80")));

        // Assert
        assertThat(transfert.etat()).isEqualTo(EtatTransfert.A_APPROUVER);
        assertThat(transfert.estAExpedier()).isFalse();
    }

    @Test
    void doitRefuserUnEnvoiSansLigne() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN, List.of()))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("lignes", TransfertIntersite.LIGNES_INVALIDES));
    }

    @Test
    void doitRefuserUnEnvoiDePlusDeCentLignes() {
        // Arrange
        List<LigneTransfert> lignes = IntStream.rangeClosed(1, TransfertIntersite.LIGNES_MAX + 1).mapToObj(rang -> ligne(rang, "1", "1"))
                .toList();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN, lignes));
    }

    @Test
    void doitFigerLaValeurALExpedition() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN, List.of(ligne(1, "5", "1")));

        // Act
        transfert.expedier(FinanceFabrique.sorties(Valorisation.de(q("5"), q("1.80"))), LE);

        // Assert
        assertThat(transfert.valeur()).isEqualByComparingTo("9.00");
        assertThat(transfert.suivi().expedieLe()).contains(LE);
        assertThat(transfert.estAExpedier()).isFalse();
        assertThat(transfert.lignes()).singleElement().extracting(LigneTransfert::rang).isEqualTo(1);
    }

    @Test
    void doitRefuserUneSecondeExpedition() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, itineraire);
        List<SortieLigne> figees = FinanceFabrique.sorties(Valorisation.de(q("5"), q("1")));

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> transfert.expedier(figees, LE));
    }

    @Test
    void doitExigerUneValorisationParLigneALExpedition() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN, List.of(ligne(1, "5", "1")));
        List<SortieLigne> aucune = Collections.emptyList();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> transfert.expedier(aucune, LE));
    }

    @Test
    void doitApprouverPuisRendreLeTransfertAExpedier() {
        // Arrange
        TransfertIntersite transfert = aApprouver();

        // Act
        transfert.approuver(modification(0, CONSEILLER));

        // Assert
        assertThat(transfert.etat()).isEqualTo(EtatTransfert.EN_TRANSIT);
        assertThat(transfert.estAExpedier()).isTrue();
        assertThat(transfert.revision().version().numero()).isEqualTo(1);
        assertThat(transfert.suivi().decision().acte()).get().satisfies(acte -> assertThat(acte.par()).isEqualTo(CONSEILLER));
        assertThat(transfert.suivi().decision().motifRefus()).isEmpty();
    }

    @Test
    void doitRefuserLeTransfertAvecSonMotif() {
        // Arrange
        TransfertIntersite transfert = aApprouver();
        Motif motif = new Motif("Budget du mois atteint");

        // Act
        transfert.refuser(motif, modification(0, CONSEILLER));

        // Assert
        assertThat(transfert.etat()).isEqualTo(EtatTransfert.REFUSE);
        assertThat(transfert.suivi().decision().motifRefus()).contains(motif);
        assertThat(transfert.estAExpedier()).isFalse();
    }

    @Test
    void doitInterdireALAuteurDApprouverSonPropreEnvoi() {
        // Arrange
        TransfertIntersite transfert = aApprouver();
        Modification parLAuteur = modification(0, CHEF);

        // Act & Assert
        assertThatExceptionOfType(ApprobationParLAuteur.class).isThrownBy(() -> transfert.approuver(parLAuteur));
    }

    @Test
    void doitRefuserUneDecisionSurUnTransfertQuiNAttendPasDApprobation() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, itineraire);
        Modification modification = modification(0, CONSEILLER);
        Motif motif = new Motif("Trop tard");

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> transfert.refuser(motif, modification));
    }

    @Test
    void doitRefuserUneDecisionSurUneVersionPerimee() {
        // Arrange
        TransfertIntersite transfert = aApprouver();
        Modification perimee = modification(3, CONSEILLER);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> transfert.approuver(perimee));
    }

    @Test
    void doitRecevoirLeTransfertEtImputerLaChargeInterneAuBeneficiaire() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, itineraire);
        ChargeInterneId id = new ChargeInterneId(UUID.randomUUID());

        // Act
        ChargeInterne charge = transfert.recevoir(new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("5"))), Optional.empty()),
                modification(0, GERANT), id);

        // Assert
        assertThat(transfert.etat()).isEqualTo(EtatTransfert.RECU);
        assertThat(transfert.suivi().reception()).get().satisfies(reception -> {
            assertThat(reception.acte().par()).isEqualTo(GERANT);
            assertThat(reception.motifEcart()).isEmpty();
        });
        assertThat(charge.id()).isEqualTo(id);
        assertThat(charge.transfert()).isEqualTo(transfert.id());
        assertThat(charge.locataire()).isEqualTo(locataire);
        assertThat(charge.imputation().site()).isEqualTo(itineraire.beneficiaire());
        assertThat(charge.imputation().origine()).isEqualTo(itineraire.emetteur());
        assertThat(charge.imputation().type()).isEqualTo(transfert.entete().typeCharge());
        assertThat(charge.montant()).isEqualByComparingTo("9.00");
        assertThat(charge.inscrite().par()).isEqualTo(GERANT);
    }

    @Test
    void doitImputerLaSeuleValeurRecueQuandUnEcartEstMotive() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, itineraire);
        Motif motif = new Motif("Sac percé");

        // Act
        ChargeInterne charge = transfert.recevoir(new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("4"))), Optional.of(motif)),
                modification(0, GERANT), new ChargeInterneId(UUID.randomUUID()));

        // Assert
        assertThat(charge.montant()).isEqualByComparingTo("7.20");
        assertThat(transfert.valeurRecue()).isEqualByComparingTo("7.20");
        assertThat(transfert.valeur()).isEqualByComparingTo("9.00");
        assertThat(transfert.suivi().reception()).get().extracting(TransfertIntersite.Reception::motifEcart).isEqualTo(Optional.of(motif));
    }

    @Test
    void doitExigerUnMotifPourUnEcartEtRefuserUneQuantiteRecueHorsBornes() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN,
                List.of(ligne(1, "5", "1"), ligne(2, "5", "1"), ligne(3, "5", "1")));
        transfert.expedier(FinanceFabrique.sorties(Valorisation.de(q("5"), q("1")), Valorisation.de(q("5"), q("1")), Valorisation.de(q("5"), q("1"))), LE);
        TransfertIntersite.ReceptionSaisie saisie = new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("6")),
                new Quantite(q("-1")), new Quantite(q("3"))), Optional.empty());
        Modification modification = modification(0, GERANT);
        ChargeInterneId id = new ChargeInterneId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> transfert.recevoir(saisie, modification, id))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(
                        new ErreurChamp("lignes[0].quantiteRecue", TransfertIntersite.QUANTITE_RECUE_INVALIDE),
                        new ErreurChamp("lignes[1].quantiteRecue", TransfertIntersite.QUANTITE_RECUE_INVALIDE),
                        new ErreurChamp("motif", TransfertIntersite.MOTIF_REQUIS));
    }

    @Test
    void doitExigerUneQuantiteRecueParLigne() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.enTransit(locataire, itineraire);
        TransfertIntersite.ReceptionSaisie saisie = new TransfertIntersite.ReceptionSaisie(List.of(), Optional.empty());
        Modification modification = modification(0, GERANT);
        ChargeInterneId id = new ChargeInterneId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> transfert.recevoir(saisie, modification, id))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("lignes", TransfertIntersite.QUANTITE_RECUE_INVALIDE));
    }

    @Test
    void doitRefuserLaReceptionDUnTransfertNonExpedie() {
        // Arrange
        TransfertIntersite transfert = FinanceFabrique.transfert(locataire, itineraire, SeuilApprobation.AUCUN, List.of(ligne(1, "5", "1")));
        TransfertIntersite.ReceptionSaisie saisie = new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("5"))), Optional.empty());
        Modification modification = modification(0, GERANT);
        ChargeInterneId id = new ChargeInterneId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> transfert.recevoir(saisie, modification, id));
    }

    @Test
    void doitRefuserLaReceptionDUnTransfertAApprouver() {
        // Arrange
        TransfertIntersite transfert = aApprouver();
        TransfertIntersite.ReceptionSaisie saisie = new TransfertIntersite.ReceptionSaisie(List.of(new Quantite(q("5"))), Optional.empty());
        Modification modification = modification(0, GERANT);
        ChargeInterneId id = new ChargeInterneId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> transfert.recevoir(saisie, modification, id));
    }

    @Test
    void doitReconstituerUnTransfertDepuisSonContenu() {
        // Arrange
        TransfertIntersite source = FinanceFabrique.enTransit(locataire, itineraire);
        TransfertIntersite.Contenu contenu = new TransfertIntersite.Contenu(source.envoi(), source.suivi(), source.lignes());

        // Act
        TransfertIntersite relu = new TransfertIntersite(source.id(), locataire, source.entete(), contenu);

        // Assert
        assertThat(relu.suivi()).isEqualTo(source.suivi());
        assertThat(relu.lignes()).isEqualTo(source.lignes());
        assertThat(relu.envoi()).isEqualTo(source.envoi());
    }

    private TransfertIntersite aApprouver() {
        return FinanceFabrique.transfert(locataire, itineraire, FinanceFabrique.seuil("1"), List.of(ligne(1, "5", "1.80")));
    }
}
