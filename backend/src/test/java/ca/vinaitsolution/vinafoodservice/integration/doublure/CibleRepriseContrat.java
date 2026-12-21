package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link CibleReprise} (VF-29 ; ADR 0136), exécuté contre la cible d'essai et contre chaque module cible sur
 * PostgreSQL (LSP) : un verdict par ligne, dans l'ordre ; valider n'écrit rien ; appliquer écrit les seules lignes à appliquer ;
 * un rejeu ne duplique rien (clé naturelle) ; une ligne illisible est rejetée avec son erreur de lecture.
 */
public interface CibleRepriseContrat {

    CibleReprise cible();

    LocataireId locataire();

    /** Deux lignes valides, de clés distinctes, numérotées 2 et 3, que le tenant n'a pas encore. */
    List<LigneRepriseVue> lignesValides();

    @Test
    default void doitPublierUnGabaritAuxEnTetesFrancaisEtAnglaisDeMemeLongueur() {
        // Act
        List<List<String>> entetes = cible().gabarit().entetes();

        // Assert
        assertThat(entetes).hasSize(2);
        assertThat(entetes.get(0)).hasSameSizeAs(entetes.get(1)).doesNotHaveDuplicates();
    }

    @Test
    default void doitRendreUnVerdictParLigneDansLOrdreSansRienEcrire() {
        // Arrange
        cible().valider(locataire(), lignesValides(), OptionsRepriseVue.AUCUNE);

        // Act
        List<VerdictRepriseVue> verdicts = cible().valider(locataire(), lignesValides(), OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::numero).containsExactly(2, 3);
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.A_APPLIQUER);
    }

    @Test
    default void doitAppliquerLesLignesAAppliquerPuisLesDireDejaPresentes() {
        // Arrange
        List<VerdictRepriseVue> appliques = cible().appliquer(locataire(), lignesValides(),
                OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Act
        List<VerdictRepriseVue> revalides = cible().valider(locataire(), lignesValides(), OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(appliques).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.APPLIQUEE);
        assertThat(revalides).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.INCHANGEE);
    }

    @Test
    default void doitNeRienDupliquerQuandLeLotEstRejoue() {
        // Arrange
        cible().appliquer(locataire(), lignesValides(), OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Act
        List<VerdictRepriseVue> rejoues = cible().appliquer(locataire(), lignesValides(), OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Assert
        assertThat(rejoues).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.INCHANGEE);
        assertThat(rejoues).extracting(VerdictRepriseVue::cle).doesNotContain("");
    }

    @Test
    default void doitRejeterUneLigneIllisibleAvecSonErreurDeLecture() {
        // Arrange
        LigneRepriseVue illisible = new LigneRepriseVue(2, Map.of(), List.of(ErreurRepriseVue.surLaLigne("integration.ligne.colonnes")));

        // Act
        List<VerdictRepriseVue> verdicts = cible().valider(locataire(), List.of(illisible), OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).singleElement().satisfies(verdict -> {
            assertThat(verdict.statut()).isEqualTo(VerdictRepriseVue.Statut.REJETEE);
            assertThat(verdict.erreurs()).contains(ErreurRepriseVue.surLaLigne("integration.ligne.colonnes"));
        });
    }
}
