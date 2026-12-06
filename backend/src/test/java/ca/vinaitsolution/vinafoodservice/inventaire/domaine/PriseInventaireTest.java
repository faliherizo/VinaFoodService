package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.LigneComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.AucunComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.EcartsAConfirmer;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.comptage;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PriseInventaireTest {

    private final DenreeId farine = InventaireFabrique.denree();
    private final DenreeId lait = InventaireFabrique.denree();
    private final PriseInventaire prise = InventaireFabrique.prise(InventaireFabrique.locataire(), InventaireFabrique.site(),
            List.of(farine, lait, farine));

    @Test
    void doitCommencerEnCoursAvecUneLigneParDenreeAPlacer() {
        // Act
        PriseInventaire commencee = InventaireFabrique.prise(InventaireFabrique.locataire(), InventaireFabrique.site(),
                List.of(farine, lait, farine));

        // Assert
        assertThat(commencee.etat()).isEqualTo(EtatPrise.EN_COURS);
        assertThat(commencee.lignes()).containsOnlyKeys(farine, lait);
        assertThat(commencee.comptees()).isZero();
        assertThat(commencee.ligne(farine)).get().extracting(LigneComptage::estComptee).isEqualTo(false);
    }

    @Test
    void doitConfirmerDOfficeUnCompteDansLeSeuil() {
        // Act
        PriseInventaire comptee = prise.compter(farine, new Ecart(q("19.5"), q("20")), SeuilEcart.PAR_DEFAUT, comptage("19.5", false));

        // Assert
        assertThat(comptee.ligne(farine)).get().extracting(LigneComptage::estAConfirmer).isEqualTo(false);
        assertThat(comptee.comptees()).isEqualTo(1);
        assertThat(comptee.aConfirmer()).isZero();
    }

    @Test
    void doitLaisserAConfirmerUnCompteHorsSeuilNonConfirme() {
        // Act
        PriseInventaire comptee = prise.compter(lait, new Ecart(q("30"), q("40")), SeuilEcart.PAR_DEFAUT, comptage("30", false));

        // Assert
        assertThat(comptee.aConfirmer()).isEqualTo(1);
        assertThat(comptee.ligne(lait)).get().extracting(LigneComptage::estAConfirmer).isEqualTo(true);
    }

    @Test
    void doitAjouterUneDenreeHorsListe() {
        // Arrange
        DenreeId sucre = InventaireFabrique.denree();

        // Act
        PriseInventaire comptee = prise.compter(sucre, new Ecart(q("2"), BigDecimal.ZERO), SeuilEcart.PAR_DEFAUT, comptage("2", true));

        // Assert
        assertThat(comptee.lignes()).containsKey(sucre);
        assertThat(comptee.aConfirmer()).isZero();
    }

    @Test
    void doitRefuserDeTerminerSansAucunComptage() {
        // Act & Assert
        assertThatThrownBy(() -> prise.terminer(LE)).isInstanceOf(AucunComptage.class)
                .extracting("code").isEqualTo("inventaire.prise.aucun-comptage");
    }

    @Test
    void doitRefuserDeTerminerAvecUnEcartAConfirmer() {
        // Arrange
        PriseInventaire comptee = prise.compter(lait, new Ecart(q("30"), q("40")), SeuilEcart.PAR_DEFAUT, comptage("30", false));

        // Act & Assert
        assertThatThrownBy(() -> comptee.terminer(LE)).isInstanceOf(EcartsAConfirmer.class)
                .extracting("code").isEqualTo("inventaire.prise.ecarts-a-confirmer");
    }

    @Test
    void doitFigerLesEcartsALaTerminaisonEtNeRegulariserQueLesNonNuls() {
        // Arrange
        PriseInventaire comptee = prise.compter(farine, new Ecart(q("19.5"), q("20")), SeuilEcart.PAR_DEFAUT, comptage("19.5", false))
                .compter(lait, new Ecart(q("40"), q("40")), SeuilEcart.PAR_DEFAUT, comptage("40", false));

        // Act
        PriseInventaire terminee = comptee.terminer(LE);

        // Assert
        assertThat(terminee.etat()).isEqualTo(EtatPrise.TERMINEE);
        assertThat(terminee.termineeLe()).contains(LE);
        assertThat(terminee.regularisations()).containsExactly(Map.entry(farine, q("-0.5")));
    }

    @Test
    void doitGarderLEcartDuCompteEtNeRienRegulariserPourUneLigneNonComptee() {
        // Arrange
        PriseInventaire comptee = prise.compter(farine, new Ecart(q("3"), BigDecimal.ZERO), SeuilEcart.PAR_DEFAUT, comptage("3", true));

        // Act
        PriseInventaire terminee = comptee.terminer(LE);

        // Assert
        assertThat(terminee.regularisations()).containsExactly(Map.entry(farine, q("3")));
        assertThat(terminee.ligne(lait)).get().extracting(LigneComptage::ecartConstate).isEqualTo(java.util.Optional.empty());
    }

    @Test
    void doitRefuserDeCompterDansUnePriseTerminee() {
        // Arrange
        PriseInventaire terminee = prise.compter(farine, new Ecart(q("20"), q("20")), SeuilEcart.PAR_DEFAUT, comptage("20", false))
                .terminer(LE);
        Ecart ecart = new Ecart(q("1"), q("1"));

        // Act & Assert
        assertThatThrownBy(() -> terminee.compter(farine, ecart, SeuilEcart.PAR_DEFAUT, comptage("1", false)))
                .isInstanceOf(PriseTerminee.class);
    }

    @Test
    void doitRefuserDeTerminerUneSecondeFois() {
        // Arrange
        PriseInventaire terminee = prise.compter(farine, new Ecart(q("20"), q("20")), SeuilEcart.PAR_DEFAUT, comptage("20", false))
                .terminer(LE);

        // Act & Assert
        assertThatThrownBy(() -> terminee.terminer(LE)).isInstanceOf(PriseTerminee.class);
    }

    @Test
    void doitPrendreLesParametresParDefautPuisLesRemplacer() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        ParametresInventaire defaut = ParametresInventaire.parDefaut(locataire);

        // Act
        ParametresInventaire remplaces = defaut.remplacer(new SeuilEcart(15), false,
                new Modification(VersionAgregat.INITIALE, InventaireFabrique.CHEF, LE));

        // Assert
        assertThat(defaut.seuil()).isEqualTo(SeuilEcart.PAR_DEFAUT);
        assertThat(defaut.estComptageAveugle()).isTrue();
        assertThat(remplaces.seuil().pourcentage()).isEqualTo(15);
        assertThat(remplaces.estComptageAveugle()).isFalse();
        assertThat(remplaces.revision().version()).isNotEqualTo(defaut.revision().version());
    }
}
