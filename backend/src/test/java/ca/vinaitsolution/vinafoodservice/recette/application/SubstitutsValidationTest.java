package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.ContenuValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Substituts saisis dans un brouillon (VF-05, EF-02) : une denrée active de la même catégorie que la denrée prévue, dans une unité
 * qu'elle sait convertir ; toutes les erreurs ensemble, une par motif.
 */
class SubstitutsValidationTest {

    private static final ContenuVersion INITIAL = ContenuVersion.initial(new Portions(10));
    private static final UUID KG = RecetteFabrique.KG.valeur();

    private final RecetteDoublures.Denrees denrees = RecetteDoublures.denrees();
    private final ContenuValidation validation = new ContenuValidation(RecetteDoublures.references(), denrees);

    @Test
    void doitRendreLaComposanteAvecSesSubstitutsDansLOrdreSaisi() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = saisie(substitut(RecetteFabrique.DINDE.valeur(), "1.5", KG),
                substitut(RecetteFabrique.TOFU.valeur(), "1.2", KG));

        // Act
        ContenuVersion contenu = validation.valider(RecetteFabrique.locataire(), saisie, INITIAL);

        // Assert
        assertThat(contenu.ingredients().getFirst().substituts()).containsExactly(
                new Substitut(RecetteFabrique.DINDE, new Quantite(new BigDecimal("1.5"), RecetteFabrique.KG)),
                new Substitut(RecetteFabrique.TOFU, new Quantite(new BigDecimal("1.2"), RecetteFabrique.KG)));
    }

    @Test
    void doitRefuserUnSubstitutInconnuOuSansDenree() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = saisie(substitut(new UUID(9L, 99L), "1", KG),
                new ModifierBrouillonCommande.SubstitutSaisi(Optional.empty(), Optional.of(BigDecimal.ONE), Optional.of(KG)));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.substitut.denree-inconnue"));
    }

    @Test
    void doitRefuserUnSubstitutRetireDuCatalogue() {
        // Arrange
        denrees.ajouter(new DenreeIngredientVue(RecetteDoublures.RETIRE, "X", "Retirée", false, RecetteDoublures.PROTEINES, KG, Map.of(),
                Map.of()));
        ModifierBrouillonCommande.Saisie saisie = saisie(substitut(RecetteDoublures.RETIRE, "1", KG));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.substitut.denree-inconnue"));
    }

    @Test
    void doitRefuserUnSubstitutDUneAutreCategorie() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = saisie(substitut(RecetteFabrique.FARINE.valeur(), "1", KG));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.substitut.categorie-differente"));
    }

    @Test
    void doitRefuserUneUniteQueLeSubstitutNeSaitPasConvertir() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = saisie(substitut(RecetteFabrique.TOFU.valeur(), "1", RecetteFabrique.ML.valeur()),
                new ModifierBrouillonCommande.SubstitutSaisi(Optional.of(RecetteFabrique.DINDE.valeur()), Optional.of(BigDecimal.ONE),
                        Optional.empty()));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.substitut.unite-sans-conversion"));
    }

    @Test
    void doitRefuserUneQuantiteDeSubstitutHorsDesBornes() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = saisie(substitut(RecetteFabrique.TOFU.valeur(), "0", KG));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.ingredient.quantite-invalide"));
    }

    @Test
    void doitRefuserDeuxFoisLeMemeSubstitut() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = saisie(substitut(RecetteFabrique.TOFU.valeur(), "1", KG),
                substitut(RecetteFabrique.TOFU.valeur(), "2", KG));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.substitut.en-double"));
    }

    @Test
    void doitRefuserPlusDeDixSubstituts() {
        // Arrange
        IntStream.range(0, 11).forEach(numero -> denrees.ajouter(new DenreeIngredientVue(new UUID(9L, numero), "P-" + numero,
                "Protéine " + numero, true, RecetteDoublures.PROTEINES, KG, Map.of(), Map.of())));
        ModifierBrouillonCommande.Saisie saisie = saisie(IntStream.range(0, 11)
                .mapToObj(numero -> substitut(new UUID(9L, numero), "1", KG)).toArray(ModifierBrouillonCommande.SubstitutSaisi[]::new));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.substituts.trop-nombreux"));
    }

    @Test
    void doitRefuserOnzeSubstitutsSansLireLeCatalogue() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = saisie(IntStream.range(0, 11)
                .mapToObj(numero -> substitut(new UUID(8L, numero), "1", KG)).toArray(ModifierBrouillonCommande.SubstitutSaisi[]::new));

        // Act
        erreurs(saisie);

        // Assert
        assertThat(denrees.lectures()).isZero();
    }

    @Test
    void doitRefuserSoixanteEtUnIngredientsSansLireLeCatalogue() {
        // Arrange
        ModifierBrouillonCommande.IngredientSaisi poulet = saisie().lignes().ingredients().getFirst();
        ModifierBrouillonCommande.Saisie saisie = new ModifierBrouillonCommande.Saisie(saisie().portionnement(), saisie().cuisson(),
                saisie().maintien(), new ModifierBrouillonCommande.Lignes(Collections.nCopies(61, poulet), List.of(), List.of()));

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("ingredients", "recette.ingredients.trop-nombreux"));
        assertThat(denrees.lectures()).isZero();
    }

    @Test
    void doitRendreLesErreursDuSubstitutAvecCellesDesAutresChamps() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = new ModifierBrouillonCommande.Saisie(new ModifierBrouillonCommande.Portionnement(
                Optional.of(0), Optional.empty(), Optional.empty(), Optional.empty()), saisie().cuisson(), saisie().maintien(),
                saisie(substitut(RecetteFabrique.FARINE.valeur(), "1", KG)).lignes());

        // Act
        List<ErreurChamp> refus = erreurs(saisie);

        // Assert
        assertThat(refus).extracting(ErreurChamp::champ).containsExactlyInAnyOrder("portionsBase", "ingredients");
    }

    private List<ErreurChamp> erreurs(ModifierBrouillonCommande.Saisie saisie) {
        try {
            validation.valider(RecetteFabrique.locataire(), saisie, INITIAL);
        } catch (ValidationEchouee refus) {
            return refus.erreurs();
        }
        throw new AssertionError("ValidationEchouee attendue");
    }

    private static ModifierBrouillonCommande.SubstitutSaisi substitut(UUID denree, String quantite, UUID unite) {
        return new ModifierBrouillonCommande.SubstitutSaisi(Optional.of(denree), Optional.of(new BigDecimal(quantite)), Optional.of(unite));
    }

    /** Un brouillon de 10 portions dont l'unique ingrédient, 1,5 kg de poulet, porte ces substituts. */
    private static ModifierBrouillonCommande.Saisie saisie(ModifierBrouillonCommande.SubstitutSaisi... substituts) {
        return new ModifierBrouillonCommande.Saisie(new ModifierBrouillonCommande.Portionnement(Optional.of(10), Optional.empty(),
                Optional.empty(), Optional.empty()), new ModifierBrouillonCommande.Cuisson(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty()), new ModifierBrouillonCommande.Maintien(Optional.empty(), Optional.empty(),
                Optional.empty()), new ModifierBrouillonCommande.Lignes(List.of(new ModifierBrouillonCommande.IngredientSaisi(
                Optional.of(RecetteFabrique.POULET.valeur()), Optional.of(new BigDecimal("1.5")), Optional.of(KG), Optional.empty(),
                List.of(substituts))), List.of(), List.of()));
    }
}
