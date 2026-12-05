package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ActiverBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ActiverBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.EditionRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.IngredientNonConforme;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Activation d'un gabarit (VF-05, EF-02) : chaque substitut doit encore être une denrée active, dans une unité qu'elle sait
 * convertir, et de la catégorie de la denrée prévue — le catalogue a pu changer depuis la saisie.
 */
class ActivationGabaritTest {

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final RecetteDoublures.Denrees denrees = RecetteDoublures.denrees();
    private final ActiverBrouillonGestionnaire activation = new ActiverBrouillonGestionnaire(new EditionRecetteGestionnaire.Services(
            recettes, RecetteDoublures.Portee.complete(), new HorlogeReglable(RecetteFabrique.INSTANT)), denrees);
    private final Recette gabarit = RecetteFabrique.nouvelle("Sauté de protéines").modifierBrouillon(RecetteFabrique.gabarit(),
            RecetteFabrique.modification(0));

    @Test
    void doitActiverUnGabaritDontLesSubstitutsSontConformes() {
        // Arrange
        recettes.ajouter(gabarit);

        // Act
        VersionAgregat version = activation.traiter(commande());

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(2));
        assertThat(recettes.charger(gabarit.locataire(), gabarit.id()).orElseThrow().versionActive().orElseThrow().contenu()
                .ingredients().getFirst().substituts()).extracting(Substitut::denree)
                .containsExactly(RecetteFabrique.TOFU, RecetteFabrique.DINDE);
    }

    @Test
    void doitRefuserUnSubstitutRetireDuCatalogue() {
        // Arrange
        recettes.ajouter(gabarit);
        remplacer(RecetteFabrique.TOFU, tofu -> new DenreeIngredientVue(tofu.id(), tofu.code(), tofu.nom(), false, tofu.categorieId(),
                tofu.unitePrincipaleId(), tofu.conversions(), tofu.allergenes()));

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> activation.traiter(commande()))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.substitut.denree-retiree");
    }

    @Test
    void doitRefuserUnSubstitutDisparuDuCatalogue() {
        // Arrange
        recettes.ajouter(gabarit);
        RecetteDoublures.Denrees sansDinde = new RecetteDoublures.Denrees();
        denrees.denrees(gabarit.locataire(), Set.of(RecetteFabrique.POULET.valeur(), RecetteFabrique.LAIT.valeur(),
                RecetteFabrique.FARINE.valeur(), RecetteFabrique.TOFU.valeur())).values().forEach(sansDinde::ajouter);
        ActiverBrouillonGestionnaire sansLaDinde = new ActiverBrouillonGestionnaire(new EditionRecetteGestionnaire.Services(recettes,
                RecetteDoublures.Portee.complete(), new HorlogeReglable(RecetteFabrique.INSTANT)), sansDinde);

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> sansLaDinde.traiter(commande()))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.substitut.denree-retiree");
    }

    @Test
    void doitRefuserUnSubstitutDontLUniteNEstPlusConvertible() {
        // Arrange
        recettes.ajouter(gabarit);
        remplacer(RecetteFabrique.TOFU, tofu -> new DenreeIngredientVue(tofu.id(), tofu.code(), tofu.nom(), true, tofu.categorieId(),
                RecetteFabrique.L.valeur(), Map.of(), tofu.allergenes()));

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> activation.traiter(commande()))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.substitut.unite-sans-conversion");
    }

    @Test
    void doitRefuserUnSubstitutPasseDansUneAutreCategorie() {
        // Arrange
        recettes.ajouter(gabarit);
        remplacer(RecetteFabrique.DINDE, dinde -> new DenreeIngredientVue(dinde.id(), dinde.code(), dinde.nom(), true,
                RecetteDoublures.EPICERIE, dinde.unitePrincipaleId(), dinde.conversions(), dinde.allergenes()));

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> activation.traiter(commande()))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.substitut.categorie-differente");
    }

    @Test
    void doitVerifierLaDenreePrevueAvantSesSubstituts() {
        // Arrange
        recettes.ajouter(gabarit);
        remplacer(RecetteFabrique.POULET, poulet -> new DenreeIngredientVue(poulet.id(), poulet.code(), poulet.nom(), false,
                poulet.categorieId(), poulet.unitePrincipaleId(), poulet.conversions(), poulet.allergenes()));

        // Act & Assert
        assertThatExceptionOfType(IngredientNonConforme.class).isThrownBy(() -> activation.traiter(commande()))
                .extracting(IngredientNonConforme::code).isEqualTo("recette.ingredient.denree-retiree");
    }

    private ActiverBrouillonCommande commande() {
        return new ActiverBrouillonCommande(gabarit.locataire(), gabarit.id(), new VersionAgregat(1), RecetteFabrique.AUTEUR);
    }

    private void remplacer(DenreeId denree, UnaryOperator<DenreeIngredientVue> modification) {
        denrees.ajouter(modification.apply(denrees.denrees(gabarit.locataire(), Set.of(denree.valeur())).get(denree.valeur())));
    }
}
