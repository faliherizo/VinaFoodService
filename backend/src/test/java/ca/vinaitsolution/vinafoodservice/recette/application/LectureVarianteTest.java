package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergeneRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ComposanteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.IngredientEchelonneVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteLectureMemoire;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryMemoire;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Lecture d'une variante d'un gabarit (VF-05, EF-02) : la composante choisie remplace la denrée prévue pour la mise à l'échelle et
 * les allergènes, ses choix possibles restent proposés, et la recette enregistrée ne change pas.
 */
class LectureVarianteTest {

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final LireVersionGestionnaire lecture = new LireVersionGestionnaire(new RecetteLectureMemoire(recettes),
            RecetteDoublures.denrees(), RecetteDoublures.Portee.complete());
    private final Recette gabarit = RecetteFabrique.gabaritActif("Sauté de protéines");

    @Test
    void doitLireLeGabaritTelQuePrevuAvecSesChoixPossibles() {
        // Arrange
        recettes.ajouter(gabarit);

        // Act
        VersionRecetteVue vue = lire(Substitutions.AUCUNE, Optional.empty());

        // Assert
        IngredientEchelonneVue proteine = vue.ingredients().getFirst();
        assertThat(proteine.ingredient().denree()).isEqualTo(RecetteFabrique.POULET);
        assertThat(proteine.composantes()).extracting(composante -> composante.denree(), ComposanteVue::estPrevue,
                ComposanteVue::estRetenue, composante -> composante.catalogue().orElseThrow().nom()).containsExactly(
                tuple(RecetteFabrique.POULET, true, true, "Poulet"),
                tuple(RecetteFabrique.TOFU, false, false, "Tofu ferme"),
                tuple(RecetteFabrique.DINDE, false, false, "Dinde"));
        assertThat(vue.ingredients().get(1).composantes()).isEmpty();
    }

    @Test
    void doitMettreALEchelleLaQuantiteDuSubstitutChoisi() {
        // Arrange
        recettes.ajouter(gabarit);

        // Act
        VersionRecetteVue vue = lire(new Substitutions(Map.of(1, RecetteFabrique.TOFU)), Optional.of(20));

        // Assert
        IngredientEchelonneVue proteine = vue.ingredients().getFirst();
        assertThat(proteine.ingredient().denree()).isEqualTo(RecetteFabrique.TOFU);
        assertThat(proteine.quantiteAProduire()).isEqualByComparingTo("2.4");
        assertThat(proteine.denree().orElseThrow().nom()).isEqualTo("Tofu ferme");
        assertThat(proteine.composantes()).extracting(ComposanteVue::estRetenue).containsExactly(false, true, false);
    }

    @Test
    void doitRecalculerLesAllergenesDeLaVariante() {
        // Arrange
        recettes.ajouter(gabarit);

        // Act
        VersionRecetteVue vue = lire(new Substitutions(Map.of(1, RecetteFabrique.TOFU)), Optional.empty());

        // Assert
        assertThat(vue.allergenes()).extracting(AllergeneRecetteVue::allergeneId, AllergeneRecetteVue::denrees).containsExactly(
                tuple(RecetteDoublures.LAIT.valeur(), List.of("Lait 2 %", "Farine")),
                tuple(RecetteDoublures.BLE.valeur(), List.of("Farine")),
                tuple(RecetteDoublures.SOJA.valeur(), List.of("Tofu ferme")));
    }

    @Test
    void doitLaisserLaRecetteEnregistreeInchangee() {
        // Arrange
        recettes.ajouter(gabarit);

        // Act
        lire(new Substitutions(Map.of(1, RecetteFabrique.DINDE)), Optional.empty());

        // Assert
        assertThat(recettes.charger(gabarit.locataire(), gabarit.id())).contains(gabarit);
    }

    @Test
    void doitRefuserUnChoixQuiNEstPasPrevu() {
        // Arrange
        recettes.ajouter(gabarit);
        Substitutions farineAuLieuDuPoulet = new Substitutions(Map.of(1, RecetteFabrique.FARINE));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> lire(farineAuLieuDuPoulet, Optional.empty()))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.non-prevue"));
    }

    @Test
    void doitRendreUnSubstitutInconnuDuCatalogueSansSupposerSonNom() {
        // Arrange
        recettes.ajouter(gabarit);
        LireVersionGestionnaire sansCatalogue = new LireVersionGestionnaire(new RecetteLectureMemoire(recettes),
                new RecetteDoublures.Denrees(), RecetteDoublures.Portee.complete());

        // Act
        VersionRecetteVue vue = sansCatalogue.traiter(new LireVersionRequete(gabarit.locataire(), gabarit.id(), 1, Optional.empty(),
                new Substitutions(Map.of(1, RecetteFabrique.TOFU)))).orElseThrow();

        // Assert
        assertThat(vue.ingredients().getFirst().composantes()).extracting(composante -> composante.catalogue().isPresent())
                .containsExactly(false, false, false);
        assertThat(vue.ingredients().getFirst().quantiteAProduire()).isEqualByComparingTo("1.2");
    }

    private VersionRecetteVue lire(Substitutions choix, Optional<Integer> portions) {
        return lecture.traiter(new LireVersionRequete(gabarit.locataire(), gabarit.id(), 1, portions, choix)).orElseThrow();
    }
}
