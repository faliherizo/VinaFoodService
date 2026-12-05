package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.ContenuValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Cuisson;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.MaintienQualite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ModeCuissonId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Pertes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portionnement;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Preparation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileService;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Validation du contenu d'un brouillon (EF-03, EF-04, EF-06) : toutes les erreurs ensemble, une par motif et par liste. */
class ContenuValidationTest {

    private static final ContenuVersion INITIAL = ContenuVersion.initial(new Portions(10));
    private static final ModifierBrouillonCommande.Cuisson SANS_CUISSON = new ModifierBrouillonCommande.Cuisson(Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty());
    private static final ModifierBrouillonCommande.Maintien SANS_MAINTIEN = new ModifierBrouillonCommande.Maintien(Optional.empty(),
            Optional.empty(), Optional.empty());
    private static final ModifierBrouillonCommande.Lignes SANS_LIGNE = new ModifierBrouillonCommande.Lignes(List.of(), List.of(),
            List.of());

    private final ContenuValidation validation = new ContenuValidation(RecetteDoublures.references(), RecetteDoublures.denrees());

    private static ModifierBrouillonCommande.Portionnement portions(Integer portions) {
        return new ModifierBrouillonCommande.Portionnement(Optional.ofNullable(portions), Optional.empty(), Optional.empty(),
                Optional.empty());
    }

    private static ModifierBrouillonCommande.Saisie saisie(ModifierBrouillonCommande.Lignes lignes) {
        return new ModifierBrouillonCommande.Saisie(portions(10), SANS_CUISSON, SANS_MAINTIEN, lignes);
    }

    private List<ErreurChamp> erreurs(ModifierBrouillonCommande.Saisie saisie, ContenuVersion actuel) {
        return erreurs(validation, saisie, actuel);
    }

    private static List<ErreurChamp> erreurs(ContenuValidation validation, ModifierBrouillonCommande.Saisie saisie,
                                             ContenuVersion actuel) {
        try {
            validation.valider(RecetteFabrique.locataire(), saisie, actuel);
        } catch (ValidationEchouee refus) {
            return refus.erreurs();
        }
        throw new AssertionError("ValidationEchouee attendue");
    }

    @Test
    void doitRendreUnContenuMinimalSansPerteNiCuisson() {
        // Act
        ContenuVersion contenu = validation.valider(RecetteFabrique.locataire(), saisie(SANS_LIGNE), INITIAL);

        // Assert
        assertThat(contenu).isEqualTo(INITIAL);
    }

    @Test
    void doitNommerChaqueChampSimpleFautif() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = new ModifierBrouillonCommande.Saisie(
                new ModifierBrouillonCommande.Portionnement(Optional.empty(), Optional.of(new ModifierBrouillonCommande.Portion(
                        Optional.of(BigDecimal.ZERO), Optional.of(UUID.randomUUID()))), Optional.of(new BigDecimal("96")),
                        Optional.of(new BigDecimal("-1"))),
                new ModifierBrouillonCommande.Cuisson(Optional.of(UUID.randomUUID()), Optional.of(-1), Optional.of(2_000),
                        Optional.of(new BigDecimal("351"))),
                new ModifierBrouillonCommande.Maintien(Optional.of("c".repeat(501)), Optional.of(new BigDecimal("-51")), Optional.of(-5)),
                SANS_LIGNE);

        // Act
        List<ErreurChamp> erreurs = erreurs(saisie, INITIAL);

        // Assert
        assertThat(erreurs).extracting(ErreurChamp::champ).containsExactlyInAnyOrder("portionsBase", "portion", "portion",
                "pertePreparation", "perteCuisson", "modeCuissonId", "tempsPreparation", "tempsCuisson", "temperatureCuisson",
                "consigneMaintien", "temperatureMaintien", "dureeMaintien");
        assertThat(erreurs).contains(new ErreurChamp("portion", "recette.unite.inconnue"),
                new ErreurChamp("portion", "recette.portion.invalide"),
                new ErreurChamp("modeCuissonId", "recette.mode-cuisson.inconnu"));
    }

    static Stream<Arguments> fautesIsolees() {
        BigDecimal un = BigDecimal.ONE;
        return Stream.of(
                Arguments.of(portionnement(new ModifierBrouillonCommande.Portion(Optional.of(BigDecimal.ZERO),
                        Optional.of(RecetteFabrique.KG.valeur())), null, null), new ErreurChamp("portion", "recette.portion.invalide")),
                Arguments.of(portionnement(null, new BigDecimal("96"), null), new ErreurChamp("pertePreparation", "recette.perte.invalide")),
                Arguments.of(portionnement(null, null, new BigDecimal("96")), new ErreurChamp("perteCuisson", "recette.perte.invalide")),
                Arguments.of(cuisson(-1, null, null), new ErreurChamp("tempsPreparation", "recette.duree.invalide")),
                Arguments.of(cuisson(null, -1, null), new ErreurChamp("tempsCuisson", "recette.duree.invalide")),
                Arguments.of(cuisson(null, null, new BigDecimal("351")), new ErreurChamp("temperatureCuisson", "recette.temperature.invalide")),
                Arguments.of(maintien(new BigDecimal("351"), null), new ErreurChamp("temperatureMaintien", "recette.temperature.invalide")),
                Arguments.of(maintien(un, -1), new ErreurChamp("dureeMaintien", "recette.duree.invalide")),
                Arguments.of(ligne("0", Optional.empty()), new ErreurChamp("ingredients", "recette.ingredient.quantite-invalide")),
                Arguments.of(ligne("1", Optional.of("p".repeat(101))), new ErreurChamp("ingredients", "recette.ingredient.precision-invalide")));
    }

    private static ModifierBrouillonCommande.Saisie portionnement(ModifierBrouillonCommande.Portion portion, BigDecimal preparation,
                                                                  BigDecimal cuisson) {
        return new ModifierBrouillonCommande.Saisie(new ModifierBrouillonCommande.Portionnement(Optional.of(10), Optional.ofNullable(portion),
                Optional.ofNullable(preparation), Optional.ofNullable(cuisson)), SANS_CUISSON, SANS_MAINTIEN, SANS_LIGNE);
    }

    private static ModifierBrouillonCommande.Saisie cuisson(Integer preparation, Integer duree, BigDecimal temperature) {
        return new ModifierBrouillonCommande.Saisie(portions(10), new ModifierBrouillonCommande.Cuisson(Optional.empty(),
                Optional.ofNullable(preparation), Optional.ofNullable(duree), Optional.ofNullable(temperature)), SANS_MAINTIEN, SANS_LIGNE);
    }

    private static ModifierBrouillonCommande.Saisie maintien(BigDecimal temperature, Integer duree) {
        return new ModifierBrouillonCommande.Saisie(portions(10), SANS_CUISSON, new ModifierBrouillonCommande.Maintien(Optional.empty(),
                Optional.ofNullable(temperature), Optional.ofNullable(duree)), SANS_LIGNE);
    }

    private static ModifierBrouillonCommande.Saisie ligne(String quantite, Optional<String> precision) {
        return saisie(new ModifierBrouillonCommande.Lignes(List.of(CommandesRecetteTest.ingredient(RecetteFabrique.POULET.valeur(), quantite,
                RecetteFabrique.KG.valeur(), precision)), List.of(), List.of()));
    }

    @ParameterizedTest
    @MethodSource("fautesIsolees")
    void doitNommerUneFauteIsolee(ModifierBrouillonCommande.Saisie saisie, ErreurChamp attendue) {
        // Act
        List<ErreurChamp> erreurs = erreurs(saisie, INITIAL);

        // Assert
        assertThat(erreurs).containsExactly(attendue);
    }

    @Test
    void doitRendreUneErreurParMotifQuelQueSoitLeNombreDeLignesFautives() {
        // Arrange
        ModifierBrouillonCommande.IngredientSaisi inconnue = CommandesRecetteTest.ingredient(UUID.randomUUID(), "1",
                RecetteFabrique.KG.valeur(), Optional.empty());
        ModifierBrouillonCommande.IngredientSaisi sansConversion = CommandesRecetteTest.ingredient(RecetteFabrique.POULET.valeur(), "0",
                RecetteFabrique.ML.valeur(), Optional.of("p\u0000"));
        ModifierBrouillonCommande.IngredientSaisi vide = new ModifierBrouillonCommande.IngredientSaisi(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty());
        ModifierBrouillonCommande.Lignes lignes = new ModifierBrouillonCommande.Lignes(List.of(inconnue, inconnue, sansConversion, vide),
                List.of("", " "), List.of(new ModifierBrouillonCommande.UstensileSaisi(Optional.of(UUID.randomUUID()), Optional.of(1)),
                new ModifierBrouillonCommande.UstensileSaisi(Optional.of(RecetteFabrique.LOUCHE.valeur()), Optional.empty()),
                new ModifierBrouillonCommande.UstensileSaisi(Optional.of(RecetteFabrique.LOUCHE.valeur()), Optional.of(21))));

        // Act
        List<ErreurChamp> erreurs = erreurs(saisie(lignes), INITIAL);

        // Assert
        assertThat(erreurs).containsExactlyInAnyOrder(new ErreurChamp("etapes", "recette.etape.texte-invalide"),
                new ErreurChamp("ingredients", "recette.ingredient.denree-inconnue"),
                new ErreurChamp("ingredients", "recette.ingredient.precision-invalide"),
                new ErreurChamp("ingredients", "recette.ingredient.quantite-invalide"),
                new ErreurChamp("ingredients", "recette.ingredient.unite-sans-conversion"),
                new ErreurChamp("ustensiles", "recette.ustensile.inconnu"),
                new ErreurChamp("ustensiles", "recette.ustensile.nombre-invalide"));
    }

    @Test
    void doitRefuserUneDenreeRetireeDuCatalogue() {
        // Arrange
        RecetteDoublures.Denrees denrees = RecetteDoublures.denrees();
        denrees.ajouter(new DenreeIngredientVue(RecetteDoublures.RETIRE,
                "X", "Retirée", false, RecetteDoublures.PROTEINES, RecetteFabrique.KG.valeur(), Map.of(), Map.of()));
        ContenuValidation avecRetiree = new ContenuValidation(RecetteDoublures.references(), denrees);
        ModifierBrouillonCommande.Lignes lignes = new ModifierBrouillonCommande.Lignes(List.of(CommandesRecetteTest.ingredient(
                RecetteDoublures.RETIRE, "1", RecetteFabrique.KG.valeur(), Optional.of(" "))), List.of(), List.of());

        // Act
        List<ErreurChamp> erreurs = erreurs(avecRetiree, saisie(lignes), INITIAL);

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("ingredients", "recette.ingredient.denree-inconnue"));
    }

    @Test
    void doitRefuserTropDEtapesDIngredientsOuDUstensilesEtUnUstensileEnDouble() {
        // Arrange
        ModifierBrouillonCommande.IngredientSaisi poulet = CommandesRecetteTest.ingredient(RecetteFabrique.POULET.valeur(), "1",
                RecetteFabrique.KG.valeur(), Optional.empty());
        ModifierBrouillonCommande.UstensileSaisi louche = new ModifierBrouillonCommande.UstensileSaisi(
                Optional.of(RecetteFabrique.LOUCHE.valeur()), Optional.of(1));

        // Act
        List<List<ErreurChamp>> erreurs = List.of(
                erreurs(saisie(new ModifierBrouillonCommande.Lignes(List.of(), Collections.nCopies(41, "Remuer."), List.of())), INITIAL),
                erreurs(saisie(new ModifierBrouillonCommande.Lignes(Collections.nCopies(61, poulet), List.of(), List.of())), INITIAL),
                erreurs(saisie(new ModifierBrouillonCommande.Lignes(List.of(), List.of(), List.of(louche, louche))), INITIAL));

        // Assert
        assertThat(erreurs).containsExactly(List.of(new ErreurChamp("etapes", "recette.etapes.trop-nombreuses")),
                List.of(new ErreurChamp("ingredients", "recette.ingredients.trop-nombreux")),
                List.of(new ErreurChamp("ustensiles", "recette.ustensile.en-double")));
    }

    @Test
    void doitAdmettreLesValeursRetireesQueLeBrouillonPortaitDeja() {
        // Arrange
        UniteId retiree = new UniteId(RecetteDoublures.RETIRE);
        ContenuVersion actuel = new ContenuVersion(new Portionnement(new Portions(10), Optional.of(new Quantite(BigDecimal.ONE, retiree)),
                Pertes.AUCUNE), new Preparation(new Cuisson(Optional.of(new ModeCuissonId(RecetteDoublures.RETIRE)), Optional.empty(),
                Optional.empty(), Optional.empty()), MaintienQualite.NON_PRECISE, List.of()), List.of(),
                List.of(new UstensileService(new UstensileId(RecetteDoublures.RETIRE), 2)));
        ModifierBrouillonCommande.Saisie saisie = new ModifierBrouillonCommande.Saisie(new ModifierBrouillonCommande.Portionnement(
                Optional.of(10), Optional.of(new ModifierBrouillonCommande.Portion(Optional.of(BigDecimal.ONE),
                Optional.of(RecetteDoublures.RETIRE))), Optional.empty(), Optional.empty()),
                new ModifierBrouillonCommande.Cuisson(Optional.of(RecetteDoublures.RETIRE), Optional.empty(), Optional.empty(),
                        Optional.empty()),
                new ModifierBrouillonCommande.Maintien(Optional.of("  "), Optional.empty(), Optional.empty()),
                new ModifierBrouillonCommande.Lignes(List.of(), List.of(), List.of(new ModifierBrouillonCommande.UstensileSaisi(
                        Optional.of(RecetteDoublures.RETIRE), Optional.of(2)))));

        // Act
        ContenuVersion contenu = validation.valider(RecetteFabrique.locataire(), saisie, actuel);

        // Assert
        assertThat(contenu).isEqualTo(actuel);
    }

    @Test
    void doitRefuserUneValeurRetireeNouvellementChoisie() {
        // Arrange
        ModifierBrouillonCommande.Saisie saisie = new ModifierBrouillonCommande.Saisie(new ModifierBrouillonCommande.Portionnement(
                Optional.of(10), Optional.of(new ModifierBrouillonCommande.Portion(Optional.of(BigDecimal.ONE), Optional.empty())),
                Optional.empty(), Optional.empty()),
                new ModifierBrouillonCommande.Cuisson(Optional.of(RecetteDoublures.RETIRE), Optional.empty(), Optional.empty(),
                        Optional.empty()), SANS_MAINTIEN, SANS_LIGNE);

        // Act
        List<ErreurChamp> erreurs = erreurs(saisie, INITIAL);

        // Assert
        assertThat(erreurs).containsExactlyInAnyOrder(new ErreurChamp("portion", "recette.unite.inconnue"),
                new ErreurChamp("modeCuissonId", "recette.mode-cuisson.inconnu"));
    }
}
