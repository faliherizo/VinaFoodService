package ca.vinaitsolution.vinafoodservice.recette.api;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.BrouillonRecetteDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecettesDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.SaisieRecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerRecettesRequete;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Traduction des demandes HTTP du bottin : filtres facultatifs, état connu, listes absentes ou à éléments nuls. */
class SaisieRecetteMappeurTest {

    @Test
    void doitIgnorerLesFiltresVidesEtPaginerParDefaut() {
        // Arrange
        RecettesDemande demande = new RecettesDemande("  ", null, null, " ", null, null);

        // Act
        ListerRecettesRequete requete = SaisieRecetteMappeur.requete(RecetteFabrique.locataire(), demande);

        // Assert
        assertThat(requete.filtres()).isEqualTo(new ListerRecettesRequete.Filtres(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty()));
        assertThat(requete.pagination().page()).isEqualTo(1);
        assertThat(requete.pagination().taille()).isEqualTo(Pagination.TAILLE_PAR_DEFAUT);
    }

    @Test
    void doitLireLaRechercheEtLEtat() {
        // Arrange
        RecettesDemande demande = new RecettesDemande("poulet", null, null, "PROPOSEE", 2, 50);

        // Act
        ListerRecettesRequete requete = SaisieRecetteMappeur.requete(RecetteFabrique.locataire(), demande);

        // Assert
        assertThat(requete.filtres().recherche()).contains("poulet");
        assertThat(requete.filtres().etat()).contains(EtatRecette.PROPOSEE);
        assertThat(requete.pagination().taille()).isEqualTo(50);
    }

    @ParameterizedTest
    @ValueSource(strings = {"poulet\u0000", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void doitRefuserUneRechercheTropLongueOuAvecCaractereDeControle(String recherche) {
        // Arrange
        RecettesDemande demande = new RecettesDemande(recherche, null, null, null, null, null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> SaisieRecetteMappeur.requete(RecetteFabrique.locataire(), demande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("recherche", "recette.recherche.invalide"));
    }

    @Test
    void doitRefuserUnEtatInconnu() {
        // Arrange
        RecettesDemande demande = new RecettesDemande(null, null, null, "active", null, null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> SaisieRecetteMappeur.requete(RecetteFabrique.locataire(), demande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("etat", "recette.etat.invalide"));
    }

    @Test
    void doitRendreVidesLesListesAbsentesEtIgnorerLesElementsNuls() {
        // Arrange
        BrouillonRecetteDemande demande = new BrouillonRecetteDemande(10, null, null, null, null, null, null, null, null, null, null, null,
                Arrays.asList("Remuer.", null), null);

        // Act
        ModifierBrouillonCommande.Saisie saisie = SaisieRecetteMappeur.brouillon(demande);

        // Assert
        assertThat(saisie.lignes()).isEqualTo(new ModifierBrouillonCommande.Lignes(List.of(), List.of("Remuer."),
                List.of()));
        assertThat(saisie.portionnement().portion()).isEmpty();
    }
}
