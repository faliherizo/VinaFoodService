package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;
import ca.vinaitsolution.vinafoodservice.integration.doublure.RepriseFabrique;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Lot de reprise (VF-29, EF-59 ; ADR 0136) : état déduit des verdicts, application rejouable, invariants. */
class LotRepriseTest {

    private final LocataireId locataire = RepriseFabrique.locataire();

    @Test
    void doitEtreValideSansErreurQuandAucuneLigneNEstRejetee() {
        // Arrange
        LotReprise lot = LotReprise.valide(RepriseFabrique.identite(locataire, 1), RepriseFabrique.depot(),
                List.of(RepriseFabrique.aAppliquer(2, "A"), RepriseFabrique.inchangee(3, "B")));

        // Act
        EtatLot etat = lot.etat();

        // Assert
        assertThat(etat).isEqualTo(EtatLot.VALIDE);
    }

    @Test
    void doitEtreValideAvecErreursQuandUneLigneEstRejetee() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(locataire, 1);

        // Act
        EtatLot etat = lot.etat();

        // Assert
        assertThat(etat).isEqualTo(EtatLot.VALIDE_AVEC_ERREURS);
    }

    @Test
    void doitEtreRejeteQuandToutesLesLignesSontRejetees() {
        // Arrange
        LotReprise lot = LotReprise.valide(RepriseFabrique.identite(locataire, 1), RepriseFabrique.depot(),
                List.of(RepriseFabrique.rejetee(2, "A")));

        // Act
        EtatLot etat = lot.etat();

        // Assert
        assertThat(etat).isEqualTo(EtatLot.REJETE);
    }

    @Test
    void doitEtreAppliqueApresUneApplicationEtAvancerSaVersion() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(locataire, 1);
        Trace application = RepriseFabrique.application();

        // Act
        LotReprise applique = lot.appliquer(List.of(RepriseFabrique.appliquee(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2")),
                application);

        // Assert
        assertThat(applique.etat()).isEqualTo(EtatLot.APPLIQUE);
        assertThat(applique.suivi()).isEqualTo(new LotReprise.Suivi(Optional.of(application), 1, VersionAgregat.INITIALE.suivante()));
        assertThat(applique.nombre(StatutLigneReprise.APPLIQUEE)).isEqualTo(1);
        assertThat(applique.identite()).isEqualTo(lot.identite());
    }

    @Test
    void doitCompterUneSecondeApplicationQuandLeLotEstRejoue() {
        // Arrange
        LotReprise applique = RepriseFabrique.lot(locataire, 1).appliquer(List.of(RepriseFabrique.appliquee(2, "REP-1"),
                RepriseFabrique.rejetee(3, "REP-2")), RepriseFabrique.application());

        // Act
        LotReprise rejoue = applique.appliquer(List.of(RepriseFabrique.inchangee(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2")),
                RepriseFabrique.application());

        // Assert
        assertThat(rejoue.suivi().applications()).isEqualTo(2);
        assertThat(rejoue.nombre(StatutLigneReprise.INCHANGEE)).isEqualTo(1);
        assertThat(rejoue.etat()).isEqualTo(EtatLot.APPLIQUE);
    }

    @Test
    void doitRefuserUneApplicationQuiNeRendPasChaqueLigneDansLOrdre() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(locataire, 1);
        List<VerdictLigne> desordre = List.of(RepriseFabrique.rejetee(3, "REP-2"), RepriseFabrique.appliquee(2, "REP-1"));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> lot.appliquer(desordre, RepriseFabrique.application()));
    }

    @Test
    void doitRefuserUneLigneEncoreAAppliquerApresUneApplication() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(locataire, 1);
        List<VerdictLigne> resultats = List.of(RepriseFabrique.aAppliquer(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2"));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> lot.appliquer(resultats, RepriseFabrique.application()));
    }

    @Test
    void doitRefuserUneLigneAppliqueeAvantTouteApplication() {
        // Arrange
        List<VerdictLigne> verdicts = List.of(RepriseFabrique.appliquee(2, "REP-1"));
        LotReprise.Identite identite = RepriseFabrique.identite(locataire, 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> LotReprise.valide(identite, RepriseFabrique.depot(), verdicts));
    }

    @Test
    void doitRefuserUnLotSansLigne() {
        // Arrange
        LotReprise.Identite identite = RepriseFabrique.identite(locataire, 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> LotReprise.valide(identite, RepriseFabrique.depot(), List.of()));
    }

    @Test
    void doitRefuserUnNumeroDeLotNul() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> RepriseFabrique.identite(locataire, 0));
    }

    @Test
    void doitRefuserUnSuiviAppliqueSansSaDerniereApplication() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new LotReprise.Suivi(Optional.empty(), 1, VersionAgregat.INITIALE));
    }

    @Test
    void doitRefuserUnSuiviNonAppliqueQuiPorteUneApplication() {
        // Arrange
        Optional<Trace> application = Optional.of(RepriseFabrique.application());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new LotReprise.Suivi(application, 0, VersionAgregat.INITIALE));
    }

    @Test
    void doitRelireUnLotReconstitueTelQuEnregistre() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(locataire, 7);

        // Act
        LotReprise relu = LotReprise.reconstituer(lot.identite(), RepriseFabrique.depot(), lot.suivi(), lot.verdicts());

        // Assert
        assertThat(relu.id()).isEqualTo(lot.id());
        assertThat(relu.locataire()).isEqualTo(locataire);
        assertThat(relu.contenu()).isEqualTo(lot.contenu());
        assertThat(relu.depot()).isEqualTo(lot.depot());
        assertThat(relu.verdicts()).isEqualTo(lot.verdicts());
    }
}
