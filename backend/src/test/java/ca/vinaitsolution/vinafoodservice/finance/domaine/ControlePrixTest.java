package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReceptionConstatee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutLigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ToleranceEcart;
import ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.ControlePrixFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;

/** Contrôle d'une ligne facturée contre le prix de référence et la quantité reçue, et ses facteurs (VF-21, EF-43 ; ADR 0104). */
class ControlePrixTest {

    private static final DenreeId POULET = ControlePrixFabrique.denree();
    private static final Optional<PrixReference> CONTRAT_2_POURCENTS = Optional.of(new PrixReference(q("88.00"), SourcePrixConvenu.CONTRAT,
            Optional.of(q("2.00"))));
    private static final Optional<PrixReference> LISTE = Optional.of(new PrixReference(q("88.00"), SourcePrixConvenu.LISTE_PRIX,
            Optional.empty()));

    private static ReceptionConstatee recue(String quantite) {
        return new ReceptionConstatee(true, Optional.of(JOUR), Map.of(POULET, q(quantite)));
    }

    private static LigneFacture facturee(String quantite, String prix) {
        return ControlePrixFabrique.ligne(POULET, quantite, prix);
    }

    @Test
    void doitSuspendreLeControleTantQueLaReceptionNEstPasAttestee() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("1"), q("5")));

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "92"), ReceptionConstatee.NON_ATTESTEE, CONTRAT_2_POURCENTS);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.SUSPENDU);
        assertThat(ligne.facteurs()).isEmpty();
        assertThat(ligne.ecart()).isEqualByComparingTo("0");
        assertThat(ligne.tolerancePourcentage()).isEqualByComparingTo("2");
        assertThat(ligne.suite()).isEmpty();
    }

    @Test
    void doitSignalerUneLigneSansPrixDeReferenceAvecLaToleranceDuTenant() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("1"), q("5")));

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "92"), recue("3"), Optional.empty());

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.SANS_PRIX);
        assertThat(ligne.facteurs()).isEmpty();
        assertThat(ligne.tolerancePourcentage()).isEqualByComparingTo("1");
    }

    @Test
    void doitJugerConformeUneLigneAuPrixConvenuEtALaQuantiteRecue() {
        // Arrange
        ControlePrix controle = new ControlePrix(ToleranceEcart.AUCUNE);

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "88"), recue("3"), LISTE);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.CONFORME);
        assertThat(ligne.ecart()).isEqualByComparingTo("0");
        assertThat(ligne.facteurs()).get().satisfies(facteurs -> {
            assertThat(facteurs.prix().source()).isEqualTo(SourcePrixConvenu.LISTE_PRIX);
            assertThat(facteurs.quantites().recue()).isEqualByComparingTo("3");
        });
    }

    @Test
    void doitRetenirUnEcartDePrixAuDelaDesTolerancesEtProposerUnCredit() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("1"), q("5")));

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "92"), recue("3"), CONTRAT_2_POURCENTS);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.EN_ECART);
        assertThat(ligne.ecart()).isEqualByComparingTo("12.00");
        assertThat(ligne.suite()).contains(NatureAjustement.CREDIT);
        assertThat(ligne.facteurs()).get().satisfies(facteurs -> {
            assertThat(facteurs.prix().convenu()).isEqualByComparingTo("88");
            assertThat(facteurs.prix().facture()).isEqualByComparingTo("92");
            assertThat(facteurs.ecartPrix()).isEqualByComparingTo("12.00");
            assertThat(facteurs.ecartQuantite()).isEqualByComparingTo("0.00");
        });
    }

    @Test
    void doitTolererUnEcartDePrixDansLePourcentageDuContrat() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("0"), q("0")));

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "89.76"), recue("3"), CONTRAT_2_POURCENTS);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.SOUS_LE_SEUIL);
        assertThat(ligne.ecart()).isEqualByComparingTo("5.28");
        assertThat(ligne.suite()).isEmpty();
    }

    @Test
    void doitTolererUnEcartDePrixDansLaToleranceEnDollarsDuTenant() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("0"), q("5")));

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "89.50"), recue("3"), LISTE);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.SOUS_LE_SEUIL);
        assertThat(ligne.ecart()).isEqualByComparingTo("4.50");
    }

    @Test
    void doitRetenirUneQuantiteFactureeAuDelaDeLaQuantiteRecue() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("0"), q("5")));

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "88"), recue("2"), LISTE);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.EN_ECART);
        assertThat(ligne.ecart()).isEqualByComparingTo("88.00");
        assertThat(ligne.suite()).contains(NatureAjustement.CREDIT);
    }

    @Test
    void doitTolererUnEcartDeQuantiteDansLaToleranceEnDollars() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("0"), q("5")));

        // Act
        LigneControlee ligne = controle.controler(facturee("10.5", "4"), recue("10"), LISTE.map(prix -> new PrixReference(q("4"),
                prix.source(), prix.tolerancePourcentage())));

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.SOUS_LE_SEUIL);
        assertThat(ligne.ecart()).isEqualByComparingTo("2.00");
    }

    @Test
    void doitProposerUneChargeQuandLeFournisseurSousFacture() {
        // Arrange
        ControlePrix controle = new ControlePrix(ToleranceEcart.AUCUNE);

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "80"), recue("3"), LISTE);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.EN_ECART);
        assertThat(ligne.ecart()).isEqualByComparingTo("-24.00");
        assertThat(ligne.suite()).contains(NatureAjustement.CHARGE);
    }

    @Test
    void doitNeRetenirQueLaComposanteHorsToleranceQuandLAutreEstToleree() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("0"), q("5")));

        // Act
        LigneControlee ligne = controle.controler(facturee("3", "89"), recue("2"), LISTE);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.EN_ECART);
        assertThat(ligne.ecart()).isEqualByComparingTo("88.00");
        assertThat(ligne.facteurs()).get().satisfies(facteurs -> assertThat(facteurs.ecartPrix()).isEqualByComparingTo("3.00"));
    }

    @Test
    void doitJugerSousLeSeuilDesEcartsQuiSeCompensentExactement() {
        // Arrange
        ControlePrix controle = new ControlePrix(new ToleranceEcart(q("0"), q("100")));

        // Act
        LigneControlee ligne = controle.controler(facturee("4", "66"), recue("3"), LISTE);

        // Assert
        assertThat(ligne.statut()).isEqualTo(StatutLigneControlee.SOUS_LE_SEUIL);
        assertThat(ligne.ecart()).isEqualByComparingTo("0.00");
    }
}
