package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireRecetteRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireReferencesRecetteRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.LireVersionRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerRecettesRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.RechercherDenreesRequete;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireReferencesRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.LireVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.ListerRecettesGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.gestionnaire.RechercherDenreesGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergenePresenceVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.AllergeneRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.IngredientEchelonneVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferencesRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteLectureMemoire;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryMemoire;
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

/** Requêtes du bottin (EF-01, EF-03, EF-05) : portée, allergènes calculés à la lecture, mise à l'échelle, propositions. */
class RequetesRecetteTest {

    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final RecetteLectureMemoire lecture = new RecetteLectureMemoire(recettes);
    private final RecetteDoublures.Denrees denrees = RecetteDoublures.denrees();
    private final RecetteDoublures.Portee ouverte = RecetteDoublures.Portee.complete();
    private final RecetteDoublures.Portee fermee = RecetteDoublures.Portee.fermee();

    private Recette enregistree(Recette recette) {
        recettes.ajouter(recette);
        return recette;
    }

    private static ListerRecettesRequete liste(Optional<UUID> allergeneExclu) {
        return new ListerRecettesRequete(RecetteFabrique.locataire(), new ListerRecettesRequete.Filtres(Optional.empty(), Optional.empty(),
                allergeneExclu, Optional.empty()), new Pagination(1, 20));
    }

    @Test
    void doitListerAvecLesAllergenesCalculesDeLaVersionAffichee() {
        // Arrange
        enregistree(RecetteFabrique.active("Poulet"));
        enregistree(RecetteFabrique.nouvelle("Crêpes"));

        // Act
        Page<RecetteResumeVue> page = new ListerRecettesGestionnaire(lecture, denrees, ouverte).traiter(liste(Optional.empty()));

        // Assert
        assertThat(page.elements()).extracting(vue -> vue.identification().nom()).containsExactly("Crêpes", "Poulet");
        assertThat(page.elements().getFirst().allergenes()).isEmpty();
        assertThat(page.elements().get(1).allergenes()).extracting(AllergenePresenceVue::allergeneId, AllergenePresenceVue::presence)
                .containsExactly(tuple(RecetteDoublures.LAIT.valeur(), "CONTIENT"), tuple(RecetteDoublures.BLE.valeur(), "CONTIENT"));
    }

    @Test
    void doitEcarterLesRecettesQuiContiennentLAllergeneExcluMemeEnTraces() {
        // Arrange
        enregistree(RecetteFabrique.active("Poulet"));
        enregistree(RecetteFabrique.nouvelle("Crêpes"));

        // Act
        Page<RecetteResumeVue> page = new ListerRecettesGestionnaire(lecture, denrees, ouverte)
                .traiter(liste(Optional.of(RecetteDoublures.LAIT.valeur())));

        // Assert
        assertThat(page.elements()).extracting(vue -> vue.identification().nom()).containsExactly("Crêpes");
    }

    @Test
    void doitFermerLeBottinSansPermissionDeLire() {
        // Arrange
        ListerRecettesGestionnaire gestionnaire = new ListerRecettesGestionnaire(lecture, denrees, fermee);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(liste(Optional.empty())));
    }

    @Test
    void doitFermerLaFicheSansPermissionDeLire() {
        // Arrange
        LireRecetteGestionnaire gestionnaire = new LireRecetteGestionnaire(lecture, fermee);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(new LireRecetteRequete(
                RecetteFabrique.locataire(), new RecetteId(UUID.randomUUID()))));
    }

    @Test
    void doitFermerLaVersionSansPermissionDeLire() {
        // Arrange
        LireVersionGestionnaire gestionnaire = new LireVersionGestionnaire(lecture, denrees, fermee);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(new LireVersionRequete(
                RecetteFabrique.locataire(), new RecetteId(UUID.randomUUID()), 1, Optional.empty())));
    }

    @Test
    void doitFermerLesListesDeChoixSansPermissionDeLire() {
        // Arrange
        LireReferencesRecetteGestionnaire gestionnaire = new LireReferencesRecetteGestionnaire(RecetteDoublures.references(), fermee);

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class)
                .isThrownBy(() -> gestionnaire.traiter(new LireReferencesRecetteRequete(RecetteFabrique.locataire())));
    }

    @Test
    void doitFermerLesPropositionsSansPermissionDeProposer() {
        // Arrange
        RechercherDenreesGestionnaire gestionnaire = new RechercherDenreesGestionnaire(denrees,
                new RecetteDoublures.Portee(Set.of(PermissionRecette.LIRE)));

        // Act & Assert
        assertThatExceptionOfType(RecetteHorsPortee.class)
                .isThrownBy(() -> gestionnaire.traiter(new RechercherDenreesRequete(RecetteFabrique.locataire(), "lait")));
    }

    @Test
    void doitLireLaFicheDUneRecette() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.active("Poulet"));

        // Act
        Optional<RecetteVue> vue = new LireRecetteGestionnaire(lecture, ouverte).traiter(new LireRecetteRequete(recette.locataire(),
                recette.id()));

        // Assert
        assertThat(vue).map(RecetteVue::version).contains(2L);
    }

    @Test
    void doitLireLaVersionAuxPortionsDeBaseParDefaut() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.active("Poulet"));

        // Act
        Optional<VersionRecetteVue> vue = new LireVersionGestionnaire(lecture, denrees, ouverte)
                .traiter(new LireVersionRequete(recette.locataire(), recette.id(), 1, Optional.empty()));

        // Assert
        assertThat(vue).get().satisfies(version -> {
            assertThat(version.rendement()).isEqualByComparingTo("85.5");
            assertThat(version.echelle().portions()).isEqualTo(10);
            assertThat(version.echelle().facteur()).isEqualByComparingTo("1");
            assertThat(version.allergenes()).extracting(AllergeneRecetteVue::allergeneId, AllergeneRecetteVue::denrees)
                    .containsExactly(tuple(RecetteDoublures.LAIT.valeur(), List.of("Lait 2 %", "Farine")),
                            tuple(RecetteDoublures.BLE.valeur(), List.of("Farine")));
        });
    }

    @Test
    void doitMettreALEchelleEtConvertirEnUnitePrincipale() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.active("Poulet"));

        // Act
        Optional<VersionRecetteVue> vue = new LireVersionGestionnaire(lecture, denrees, ouverte)
                .traiter(new LireVersionRequete(recette.locataire(), recette.id(), 1, Optional.of(148)));

        // Assert
        assertThat(vue.orElseThrow().ingredients()).extracting(IngredientEchelonneVue::rang, IngredientEchelonneVue::quantiteAProduire,
                IngredientEchelonneVue::enUnitePrincipale).containsExactly(
                tuple(1, new BigDecimal("22.2"), Optional.of(new BigDecimal("22.2"))),
                tuple(2, new BigDecimal("7400"), Optional.of(new BigDecimal("7.4"))),
                tuple(3, new BigDecimal("0.888"), Optional.of(new BigDecimal("0.888"))));
    }

    @Test
    void doitSignalerUneDenreeDisparueOuSansConversionSansSupposerDeFacteur() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.active("Poulet"));
        RecetteDoublures.Denrees partielles = new RecetteDoublures.Denrees();
        partielles.ajouter(new DenreeIngredientVue(RecetteFabrique.LAIT.valeur(), "LAI-0002", "Lait 2 %", true,
                RecetteDoublures.LAITIERS, RecetteFabrique.L.valeur(), Map.of(), Map.of()));

        // Act
        Optional<VersionRecetteVue> vue = new LireVersionGestionnaire(lecture, partielles, ouverte)
                .traiter(new LireVersionRequete(recette.locataire(), recette.id(), 1, Optional.empty()));

        // Assert
        assertThat(vue.orElseThrow().ingredients()).extracting(ingredient -> ingredient.denree().isPresent(),
                IngredientEchelonneVue::enUnitePrincipale).containsExactly(tuple(false, Optional.empty()), tuple(true, Optional.empty()),
                tuple(false, Optional.empty()));
        assertThat(vue.orElseThrow().allergenes()).isEmpty();
    }

    @Test
    void doitRendreVideUneVersionInconnueEtLireUnBrouillonVide() {
        // Arrange
        Recette recette = enregistree(RecetteFabrique.nouvelle("Crêpes"));
        LireVersionGestionnaire gestionnaire = new LireVersionGestionnaire(lecture, denrees, ouverte);

        // Act
        Optional<VersionRecetteVue> inconnue = gestionnaire.traiter(new LireVersionRequete(recette.locataire(), recette.id(), 4,
                Optional.empty()));

        // Assert
        assertThat(inconnue).isEmpty();
        assertThat(gestionnaire.traiter(new LireVersionRequete(recette.locataire(), recette.id(), 1, Optional.empty())))
                .map(VersionRecetteVue::ingredients).contains(List.of());
    }

    @Test
    void doitRendreLesListesDeChoixDesCinqUsages() {
        // Act
        ReferencesRecetteVue references = new LireReferencesRecetteGestionnaire(RecetteDoublures.references(), ouverte)
                .traiter(new LireReferencesRecetteRequete(RecetteFabrique.locataire()));

        // Assert
        assertThat(List.of(references.typesPlat(), references.modesCuisson(), references.ustensiles(), references.unites(),
                references.allergenes())).extracting(List::size).containsExactly(3, 2, 2, 4, 3);
    }

    @Test
    void doitProposerLesDenreesActivesDontLeNomContientLeTexte() {
        // Act
        List<DenreeIngredientVue> proposees = new RechercherDenreesGestionnaire(denrees, ouverte)
                .traiter(new RechercherDenreesRequete(RecetteFabrique.locataire(), "  LAIT "));

        // Assert
        assertThat(proposees).extracting(DenreeIngredientVue::nom).containsExactly("Lait 2 %");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"l", "  x ", "lait\u0000", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void doitRefuserUneRechercheTropCourteTropLongueOuAvecCaractereDeControle(String recherche) {
        // Arrange
        RechercherDenreesGestionnaire gestionnaire = new RechercherDenreesGestionnaire(denrees, ouverte);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> gestionnaire.traiter(new RechercherDenreesRequete(RecetteFabrique.locataire(), recherche)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("recherche", "recette.recherche.invalide"));
    }
}
