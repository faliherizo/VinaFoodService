package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.LotReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.LotRepriseRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du dépôt des lots de reprise, exécuté contre la doublure et contre PostgreSQL (LSP) : un lot se relit tel qu'enregistré
 * (fichier compris), dans son tenant seulement ; une application s'enregistre sur la version lue ; les numéros se suivent par tenant.
 */
public interface LotRepriseRepositoryContrat {

    LotRepriseRepository depot();

    @Test
    default void doitRelireUnLotValideIdentique() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(RepriseFabrique.locataire(), 1);
        depot().ajouter(lot);

        // Act
        Optional<LotReprise> relu = depot().verrouiller(lot.locataire(), lot.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(lot);
    }

    @Test
    default void doitRelireLaDateDOuvertureSaisieAuDepot() {
        // Arrange
        LocalDate ouverture = LocalDate.of(2026, 11, 28);
        LotReprise lot = LotReprise.valide(RepriseFabrique.identite(RepriseFabrique.locataire(), 1), new LotReprise.Depot(
                new ContenuLot(RepriseFabrique.DENREES, false, Optional.of(ouverture), RepriseFabrique.FICHIER),
                new Trace(RepriseFabrique.AUTEUR, RepriseFabrique.INSTANT)), List.of(RepriseFabrique.aAppliquer(2, "REP-1")));
        depot().ajouter(lot);

        // Act
        Optional<LotReprise> relu = depot().verrouiller(lot.locataire(), lot.id());

        // Assert
        assertThat(relu).get().extracting(trouve -> trouve.contenu().dateOuverture()).isEqualTo(Optional.of(ouverture));
    }

    @Test
    default void doitNumeroterLesLotsDeChaqueTenantDepuisUn() {
        // Arrange
        LocataireId locataire = RepriseFabrique.locataire();
        int premier = depot().prochainNumero(locataire);
        depot().ajouter(RepriseFabrique.lot(locataire, premier));

        // Act
        int second = depot().prochainNumero(locataire);

        // Assert
        assertThat(List.of(premier, second, depot().prochainNumero(RepriseFabrique.locataire()))).containsExactly(1, 2, 1);
    }

    @Test
    default void doitTaireLeLotDUnAutreTenant() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(RepriseFabrique.locataire(), 1);
        depot().ajouter(lot);

        // Act
        Optional<LotReprise> relu = depot().verrouiller(RepriseFabrique.locataire(), lot.id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRelireUnLotAppliqueAvecSesNouveauxVerdicts() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(RepriseFabrique.locataire(), 1);
        depot().ajouter(lot);
        LotReprise applique = lot.appliquer(List.of(RepriseFabrique.appliquee(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2")),
                RepriseFabrique.application());

        // Act
        depot().mettreAJour(applique, VersionAgregat.INITIALE);

        // Assert
        assertThat(depot().verrouiller(lot.locataire(), lot.id())).get().usingRecursiveComparison().isEqualTo(applique);
    }

    @Test
    default void doitRefuserUneApplicationSurUneVersionDepassee() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(RepriseFabrique.locataire(), 1);
        depot().ajouter(lot);
        LotReprise applique = lot.appliquer(List.of(RepriseFabrique.appliquee(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2")),
                RepriseFabrique.application());
        depot().mettreAJour(applique, VersionAgregat.INITIALE);
        LotReprise rejoue = applique.appliquer(List.of(RepriseFabrique.inchangee(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2")),
                RepriseFabrique.application());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> depot().mettreAJour(rejoue, VersionAgregat.INITIALE))
                .satisfies(conflit -> assertThat(conflit.sujetAuteur()).contains(RepriseFabrique.AUTEUR.sujet()));
    }

    @Test
    default void doitNommerLAuteurDuDepotQuandLeLotNAJamaisEteApplique() {
        // Arrange
        LotReprise lot = RepriseFabrique.lot(RepriseFabrique.locataire(), 1);
        depot().ajouter(lot);
        LotReprise applique = lot.appliquer(List.of(RepriseFabrique.appliquee(2, "REP-1"), RepriseFabrique.rejetee(3, "REP-2")),
                RepriseFabrique.application());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> depot().mettreAJour(applique, VersionAgregat.INITIALE.suivante()))
                .satisfies(conflit -> assertThat(conflit.modifieLe()).isEqualTo(RepriseFabrique.INSTANT));
    }
}
