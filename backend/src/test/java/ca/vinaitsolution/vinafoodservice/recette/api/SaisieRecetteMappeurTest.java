package ca.vinaitsolution.vinafoodservice.recette.api;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.BrouillonRecetteDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.IngredientDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecettesDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.SubstitutDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.mappeur.SaisieRecetteMappeur;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerRecettesRequete;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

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

    @Test
    void doitLireLesComposantesChoisiesParRang() {
        // Arrange
        List<String> saisies = List.of("1:" + RecetteFabrique.TOFU.valeur(), "60:" + RecetteFabrique.DINDE.valeur());

        // Act
        Substitutions choix = SaisieRecetteMappeur.substitutions(saisies);

        // Assert
        assertThat(choix.parRang()).containsExactlyInAnyOrderEntriesOf(Map.of(1, RecetteFabrique.TOFU, 60, RecetteFabrique.DINDE));
    }

    @Test
    void doitLireUneAbsenceDeChoixCommeLaRecettePrevue() {
        // Act
        Substitutions choix = SaisieRecetteMappeur.substitutions(null);

        // Assert
        assertThat(choix).isEqualTo(Substitutions.AUCUNE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"premier:tofu", "0:00000000-0000-4000-8000-00000000d004", "1:pas-un-uuid", "100:00000000-0000-4000-8000-00000000d004",
            "1-00000000-0000-4000-8000-00000000d004"})
    void doitRefuserUneComposanteMalFormee(String saisie) {
        // Arrange
        List<String> saisies = List.of(saisie);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> SaisieRecetteMappeur.substitutions(saisies))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.invalide"));
    }

    @Test
    void doitRefuserDeuxChoixPourLeMemeRang() {
        // Arrange
        List<String> saisies = List.of("1:" + RecetteFabrique.TOFU.valeur(), "1:" + RecetteFabrique.DINDE.valeur());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> SaisieRecetteMappeur.substitutions(saisies))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.invalide"));
    }

    @Test
    void doitRefuserPlusDeChoixQueDIngredientsPossibles() {
        // Arrange
        List<String> saisies = IntStream.rangeClosed(1, 61).mapToObj(rang -> rang + ":" + RecetteFabrique.TOFU.valeur()).toList();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> SaisieRecetteMappeur.substitutions(saisies))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.invalide"));
    }

    @Test
    void doitTransmettreLesSubstitutsSaisisDUnIngredient() {
        // Arrange
        BrouillonRecetteDemande demande = new BrouillonRecetteDemande(10, null, null, null, null, null, null, null, null, null, null,
                List.of(new IngredientDemande(RecetteFabrique.POULET.valeur(), BigDecimal.ONE, RecetteFabrique.KG.valeur(), null,
                        Arrays.asList(new SubstitutDemande(RecetteFabrique.TOFU.valeur(), new BigDecimal("1.2"), RecetteFabrique.KG.valeur()),
                                null))), null, null);

        // Act
        ModifierBrouillonCommande.Saisie saisie = SaisieRecetteMappeur.brouillon(demande);

        // Assert
        assertThat(saisie.lignes().ingredients().getFirst().substituts()).containsExactly(new ModifierBrouillonCommande.SubstitutSaisi(
                Optional.of(RecetteFabrique.TOFU.valeur()), Optional.of(new BigDecimal("1.2")), Optional.of(RecetteFabrique.KG.valeur())));
    }
}
