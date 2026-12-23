package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.DesignerUniteMasseCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.DesignerUniteMasseGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireNutritionVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireParametresNutritionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireNutritionVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.service.NormesNutrition;
import ca.vinaitsolution.vinafoodservice.recette.application.service.SourcesNutrition;
import ca.vinaitsolution.vinafoodservice.recette.doublure.NormeRecetteMemoire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireParametresNutritionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutrimentVersionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.NutritionVersionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ParametresNutritionVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.politique.PolitiqueArrondiEtiquetageSanteCanada;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.CauseExclusion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientExclu;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ValeursDenree;
import ca.vinaitsolution.vinafoodservice.recette.doublure.ParametresNutritionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteLectureMemoire;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Valeur nutritive de la recette (VF-05b) : désignation de l'unité « gramme » sous portée de tout le tenant et verrou de version,
 * valeur par portion de la version ou de sa variante, ce qui manque nommé.
 */
class NutritionRecetteApplicationTest {

    private static final UniteId G = new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000a009"));
    private static final BigDecimal MILLIEME = new BigDecimal("0.001");

    private static final NormeRecette NORME = new NormeRecetteMemoire();

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final ParametresNutritionRepositoryMemoire parametres = new ParametresNutritionRepositoryMemoire();
    private final RecetteDoublures.Denrees denrees = denrees();
    private final Recette gabarit = RecetteFabrique.gabaritActif("Sauté de protéines");

    /**
     * Pesables en g (1 g = 0,001 kg ou 0,001 l) : poulet (120 kcal, 22,5 g de protéines pour 100 g), lait (130 kcal et 300 mg de
     * calcium par portion de 250 ml), tofu (144 kcal pour 100 g) ; farine sans valeurs.
     */
    private static RecetteDoublures.Denrees denrees() {
        RecetteDoublures.Denrees connues = new RecetteDoublures.Denrees();
        connues.ajouter(denree(RecetteFabrique.POULET, "Poulet", RecetteFabrique.KG, Map.of(G.valeur(), MILLIEME)));
        connues.ajouter(denree(RecetteFabrique.LAIT, "Lait 2 %", RecetteFabrique.L, Map.of(G.valeur(), MILLIEME,
                RecetteFabrique.ML.valeur(), MILLIEME)));
        connues.ajouter(denree(RecetteFabrique.FARINE, "Farine", RecetteFabrique.KG, Map.of(G.valeur(), MILLIEME)));
        connues.ajouter(denree(RecetteFabrique.TOFU, "Tofu ferme", RecetteFabrique.KG, Map.of(G.valeur(), MILLIEME)));
        connues.nourrir(RecetteFabrique.POULET.valeur(), ValeursDenree.pourCentGrammes(Map.of("ENERGIE", new BigDecimal("120"),
                "PROTEINES", new BigDecimal("22.5"))));
        connues.nourrir(RecetteFabrique.LAIT.valeur(), ValeursDenree.parPortion(new Quantite(new BigDecimal("250"), RecetteFabrique.ML),
                Map.of("ENERGIE", new BigDecimal("130"), "CALCIUM", new BigDecimal("300"))));
        connues.nourrir(RecetteFabrique.TOFU.valeur(), ValeursDenree.pourCentGrammes(Map.of("ENERGIE", new BigDecimal("144"))));
        return connues;
    }

    private static DenreeIngredientVue denree(DenreeId id, String nom, UniteId principale, Map<UUID, BigDecimal> conversions) {
        return new DenreeIngredientVue(id.valeur(), "C-" + nom, nom, true, RecetteDoublures.PROTEINES, principale.valeur(), conversions, Map.of());
    }

    private LireNutritionVersionGestionnaire nutrition(RecetteDoublures.Portee portee) {
        return new LireNutritionVersionGestionnaire(new SourcesNutrition(new RecetteLectureMemoire(recettes),
                parametres, denrees), new NormesNutrition(NORME, new PolitiqueArrondiEtiquetageSanteCanada()), portee);
    }

    private DesignerUniteMasseGestionnaire designation(RecetteDoublures.Portee portee) {
        return new DesignerUniteMasseGestionnaire(parametres, RecetteDoublures.references(), portee, new HorlogeReglable(RecetteFabrique.INSTANT));
    }

    private DesignerUniteMasseCommande designer(UUID unite, long versionLue) {
        return new DesignerUniteMasseCommande(gabarit.locataire(), Optional.ofNullable(unite), new VersionAgregat(versionLue), RecetteFabrique.AUTEUR);
    }

    private LireNutritionVersionRequete lire(Substitutions substitutions) {
        return new LireNutritionVersionRequete(gabarit.locataire(), gabarit.id(), 1, substitutions);
    }

    private void designerLeGramme() {
        parametres.enregistrer(ParametresNutrition.parDefaut(gabarit.locataire()).designer(G, RecetteFabrique.modification(0)),
                VersionAgregat.INITIALE);
    }

    @Test
    void doitLireAucuneUniteALaVersionZeroAvantLaDesignation() {
        // Arrange
        LireParametresNutritionGestionnaire lecture = new LireParametresNutritionGestionnaire(parametres, RecetteDoublures.Portee.complete());

        // Act
        ParametresNutritionVue vue = lecture.traiter(new LireParametresNutritionRequete(gabarit.locataire()));

        // Assert
        assertThat(vue).isEqualTo(new ParametresNutritionVue(Optional.empty(), 0));
    }

    @Test
    void doitRefuserLaLectureDesParametresSansLaPermissionDeLire() {
        // Arrange
        LireParametresNutritionGestionnaire lecture = new LireParametresNutritionGestionnaire(parametres, RecetteDoublures.Portee.fermee());
        LireParametresNutritionRequete requete = new LireParametresNutritionRequete(gabarit.locataire());

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> lecture.traiter(requete));
    }

    @Test
    void doitDesignerUneUniteEnVigueurPuisLaRelire() {
        // Arrange
        DesignerUniteMasseGestionnaire gestionnaire = designation(RecetteDoublures.Portee.complete());

        // Act
        VersionAgregat version = gestionnaire.traiter(designer(RecetteFabrique.KG.valeur(), 0));

        // Assert
        assertThat(version.numero()).isEqualTo(1);
        assertThat(new LireParametresNutritionGestionnaire(parametres, RecetteDoublures.Portee.complete())
                .traiter(new LireParametresNutritionRequete(gabarit.locataire())))
                .isEqualTo(new ParametresNutritionVue(Optional.of(RecetteFabrique.KG.valeur()), 1));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "00000000-0000-4000-8000-00000000c0ff")
    void doitRefuserUneUniteRetireeOuAbsenteSurLeChampUniteMasse(UUID unite) {
        // Arrange
        DesignerUniteMasseGestionnaire gestionnaire = designation(RecetteDoublures.Portee.complete());
        DesignerUniteMasseCommande commande = designer(unite, 0);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ, ErreurChamp::code).containsExactly(tuple("uniteMasseId", ParametresNutrition.UNITE_INCONNUE));
    }

    @Test
    void doitReserverLaDesignationALaPorteeDeToutLeTenant() {
        // Arrange
        DesignerUniteMasseGestionnaire gestionnaire = designation(new RecetteDoublures.Portee(Set.of(PermissionRecette.LIRE,
                PermissionRecette.ECRIRE, PermissionRecette.PROPOSER)));
        DesignerUniteMasseCommande commande = designer(RecetteFabrique.KG.valeur(), 0);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitRefuserUneDesignationSurUneVersionDepassee() {
        // Arrange
        DesignerUniteMasseGestionnaire gestionnaire = designation(RecetteDoublures.Portee.complete());
        gestionnaire.traiter(designer(RecetteFabrique.KG.valeur(), 0));
        DesignerUniteMasseCommande perimee = designer(RecetteFabrique.L.valeur(), 0);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> gestionnaire.traiter(perimee));
    }

    @Test
    void doitDireQueLUniteNEstPasDesigneeSansRienCompter() {
        // Arrange
        recettes.ajouter(gabarit);

        // Act
        Optional<NutritionVersionVue> vue = nutrition(RecetteDoublures.Portee.complete()).traiter(lire(Substitutions.AUCUNE));

        // Assert
        assertThat(vue).get().satisfies(lue -> {
            assertThat(lue.uniteMasseDesignee()).isFalse();
            assertThat(lue.nutriments()).isEmpty();
            assertThat(lue.exclus()).isEmpty();
            assertThat(lue.portionsBase()).isEqualTo(10);
            assertThat(lue.arrondi()).isEqualTo("SANTE_CANADA");
            assertThat(lue.valeursQuotidiennes()).isEqualTo("SANTE_CANADA");
        });
    }

    @Test
    void doitCalculerLaValeurParPortionArrondieAvecLaValeurQuotidienneEtNommerCeQuiManque() {
        // Arrange
        recettes.ajouter(gabarit);
        designerLeGramme();

        // Act
        NutritionVersionVue vue = nutrition(RecetteDoublures.Portee.complete()).traiter(lire(Substitutions.AUCUNE)).orElseThrow();

        // Assert
        assertThat(vue.uniteMasseDesignee()).isTrue();
        assertThat(vue.exclus()).containsExactly(new IngredientExclu(3, "Farine", CauseExclusion.VALEURS_ABSENTES));
        assertThat(vue.nutriments()).extracting(NutrimentVersionVue::nutriment, NutrimentVersionVue::unite,
                        nutriment -> nutriment.parPortion().toPlainString(), nutriment -> nutriment.arrondie().stripTrailingZeros().toPlainString(),
                        NutrimentVersionVue::pourcentageValeurQuotidienne, NutrimentVersionVue::denreesManquantes)
                .containsExactly(tuple("ENERGIE", "KCAL", "206.000", "210", Optional.empty(), List.of("Farine")),
                        tuple("PROTEINES", "G", "33.750", "34", Optional.empty(), List.of("Lait 2 %", "Farine")),
                        tuple("CALCIUM", "MG", "60.000", "60", Optional.of(10), List.of("Poulet", "Farine")));
    }

    @Test
    void doitCalculerUneVersionSansIngredientSansLireLeCatalogue() {
        // Arrange
        Recette brouillon = RecetteFabrique.nouvelle("Brouillon sans ingrédient");
        recettes.ajouter(brouillon);
        designerLeGramme();

        // Act
        NutritionVersionVue vue = nutrition(RecetteDoublures.Portee.complete())
                .traiter(new LireNutritionVersionRequete(brouillon.locataire(), brouillon.id(), 1, Substitutions.AUCUNE)).orElseThrow();

        // Assert
        assertThat(vue.uniteMasseDesignee()).isTrue();
        assertThat(vue.exclus()).isEmpty();
        assertThat(denrees.lectures()).isZero();
    }

    @Test
    void doitSuivreLaVarianteChoisieSansCreerDeRecette() {
        // Arrange
        recettes.ajouter(gabarit);
        designerLeGramme();

        // Act
        NutritionVersionVue vue = nutrition(RecetteDoublures.Portee.complete())
                .traiter(lire(new Substitutions(Map.of(1, RecetteFabrique.TOFU)))).orElseThrow();

        // Assert
        assertThat(vue.nutriments()).first().extracting(NutrimentVersionVue::parPortion).isEqualTo(new BigDecimal("198.800"));
        assertThat(recettes.charger(gabarit.locataire(), gabarit.id())).get().usingRecursiveComparison().isEqualTo(gabarit);
    }

    @Test
    void doitNommerParSonIdentifiantUneDenreeQueLeCatalogueNeConnaitPlus() {
        // Arrange
        recettes.ajouter(gabarit);
        designerLeGramme();

        // Act
        NutritionVersionVue vue = nutrition(RecetteDoublures.Portee.complete())
                .traiter(lire(new Substitutions(Map.of(1, RecetteFabrique.DINDE)))).orElseThrow();

        // Assert
        assertThat(vue.exclus()).extracting(IngredientExclu::nom, IngredientExclu::cause).containsExactly(
                tuple(RecetteFabrique.DINDE.valeur().toString(), CauseExclusion.VALEURS_ABSENTES), tuple("Farine", CauseExclusion.VALEURS_ABSENTES));
    }

    @Test
    void doitRendreVideUneVersionInconnue() {
        // Arrange
        LireNutritionVersionRequete inconnue = new LireNutritionVersionRequete(gabarit.locataire(), new RecetteId(UUID.randomUUID()), 1,
                Substitutions.AUCUNE);

        // Act
        Optional<NutritionVersionVue> vue = nutrition(RecetteDoublures.Portee.complete()).traiter(inconnue);

        // Assert
        assertThat(vue).isEmpty();
    }

    @Test
    void doitRefuserLaLectureSansLaPermissionDeLire() {
        // Arrange
        LireNutritionVersionGestionnaire gestionnaire = nutrition(RecetteDoublures.Portee.fermee());
        LireNutritionVersionRequete requete = lire(Substitutions.AUCUNE);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @Test
    void doitRefuserUneSubstitutionNonPrevue() {
        // Arrange
        recettes.ajouter(gabarit);
        LireNutritionVersionGestionnaire gestionnaire = nutrition(RecetteDoublures.Portee.complete());
        LireNutritionVersionRequete requete = lire(new Substitutions(Map.of(2, RecetteFabrique.TOFU)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }
}
