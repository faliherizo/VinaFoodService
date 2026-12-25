package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DemandeVarianteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.GabaritActifVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat du port publié des variantes servies (VF-89), exécuté contre la doublure et contre PostgreSQL (LSP) : gabarits et variantes
 * relus sur la <strong>version active</strong>, jamais un brouillon ; denrées nommées par {@link #denrees()}.
 */
public interface VariantesServiesContrat {

    RecetteRepository recettes();

    VariantesServies variantes();

    /** Denrées nommées : Poulet, Tofu ; la dinde est inconnue du catalogue. */
    DenreesNommees denrees();

    /** Gabarit actif (version 1) ; avec un brouillon 2 sans substitut si demandé. */
    private Recette gabarit(LocataireId locataire, String nom, boolean avecBrouillon) {
        Recette recette = RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), nom);
        recettes().ajouter(recette);
        Recette active = recette.modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1));
        Recette finale = avecBrouillon ? active.ouvrirVersion(RecetteFabrique.modification(2))
                .modifierBrouillon(RecetteFabrique.sansLait(), RecetteFabrique.modification(3)) : active;
        recettes().mettreAJour(finale, VersionAgregat.INITIALE);
        return finale;
    }

    private Recette simple(LocataireId locataire, String nom) {
        Recette recette = RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), nom);
        recettes().ajouter(recette);
        Recette active = recette.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1));
        recettes().mettreAJour(active, VersionAgregat.INITIALE);
        return active;
    }

    private static DemandeVarianteVue demande(Recette recette, Map<Integer, UUID> choix) {
        return new DemandeVarianteVue(recette.id().valeur(), choix);
    }

    @Test
    default void doitPublierLesComposantesSubstituablesNommeesDUnGabaritActif() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        denrees().nommer(RecetteFabrique.POULET.valeur(), "Poulet").nommer(RecetteFabrique.TOFU.valeur(), "Tofu");
        Recette recette = gabarit(locataire, "Sauté de protéines", true);

        // Act
        Map<UUID, GabaritActifVue> gabarits = variantes().gabarits(locataire, Set.of(recette.id().valeur()));

        // Assert
        assertThat(gabarits).containsOnlyKeys(recette.id().valeur());
        assertThat(gabarits.get(recette.id().valeur())).satisfies(gabarit -> {
            assertThat(gabarit.version()).isEqualTo(1);
            assertThat(gabarit.composantes()).containsExactly(new GabaritActifVue.Composante(1,
                    new GabaritActifVue.Denree(RecetteFabrique.POULET.valeur(), Optional.of("Poulet")), List.of(
                    new GabaritActifVue.Denree(RecetteFabrique.TOFU.valeur(), Optional.of("Tofu")),
                    new GabaritActifVue.Denree(RecetteFabrique.DINDE.valeur(), Optional.empty()))));
        });
    }

    @Test
    default void doitTaireLesRecettesQuiNeSontPasDesGabaritsSansLireLeCatalogue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = simple(locataire, "Poulet à la crème");

        // Act
        Map<UUID, GabaritActifVue> gabarits = variantes().gabarits(locataire, Set.of(recette.id().valeur(), UUID.randomUUID()));

        // Assert
        assertThat(gabarits).isEmpty();
        assertThat(denrees().lectures()).isZero();
    }

    @Test
    default void doitTaireLeGabaritDUnAutreTenant() {
        // Arrange
        Recette recette = gabarit(new LocataireId(UUID.randomUUID()), "Sauté de protéines", false);

        // Act
        Map<UUID, GabaritActifVue> gabarits = variantes().gabarits(new LocataireId(UUID.randomUUID()), Set.of(recette.id().valeur()));

        // Assert
        assertThat(gabarits).isEmpty();
    }

    @Test
    default void doitRelireLaVarianteSurLaVersionActive() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, "Sauté de protéines", true);

        // Act
        List<VarianteServieVue> lues = variantes().variantes(locataire, List.of(demande(recette, Map.of(1, RecetteFabrique.TOFU.valeur()))));

        // Assert
        assertThat(lues).singleElement().satisfies(lue -> {
            assertThat(lue.etat()).isEqualTo(VarianteServieVue.Etat.APPLICABLE);
            assertThat(lue.composition()).get().satisfies(composition -> {
                assertThat(composition.id()).isEqualTo(recette.id().valeur());
                assertThat(composition.nom()).isEqualTo("Sauté de protéines");
                assertThat(composition.typePlatId()).isEqualTo(RecetteFabrique.CASSEROLE.valeur());
                assertThat(composition.version()).isEqualTo(1);
                assertThat(composition.portionsBase()).isEqualTo(10);
                assertThat(composition.lignes()).hasSize(3).first().isEqualTo(new LigneCompositionVue(1, RecetteFabrique.TOFU.valeur(),
                        new BigDecimal("1.2"), RecetteFabrique.KG.valeur()));
            });
        });
    }

    @Test
    default void doitRendreChaqueDemandeDansLOrdreAvecSonEtat() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, "Sauté de protéines", false);
        List<DemandeVarianteVue> demandes = List.of(demande(recette, Map.of()),
                demande(recette, Map.of(2, RecetteFabrique.TOFU.valeur())), demande(recette, Map.of(9, RecetteFabrique.TOFU.valeur())),
                demande(recette, Map.of(0, RecetteFabrique.TOFU.valeur())), demande(recette, Map.of(61, RecetteFabrique.TOFU.valeur())),
                new DemandeVarianteVue(UUID.randomUUID(), Map.of()));

        // Act
        List<VarianteServieVue> lues = variantes().variantes(locataire, demandes);

        // Assert
        assertThat(lues).extracting(VarianteServieVue::demande).containsExactlyElementsOf(demandes);
        assertThat(lues).extracting(VarianteServieVue::etat).containsExactly(VarianteServieVue.Etat.APPLICABLE,
                VarianteServieVue.Etat.NON_PREVUE, VarianteServieVue.Etat.NON_PREVUE, VarianteServieVue.Etat.NON_PREVUE,
                VarianteServieVue.Etat.NON_PREVUE, VarianteServieVue.Etat.SANS_VERSION_ACTIVE);
        assertThat(lues.getFirst().composition()).get().extracting(CompositionRecetteVue::lignes)
                .satisfies(lignes -> assertThat(lignes.getFirst().denreeId()).isEqualTo(RecetteFabrique.POULET.valeur()));
    }

    @Test
    default void doitTaireLaVarianteDUnAutreTenant() {
        // Arrange
        Recette recette = gabarit(new LocataireId(UUID.randomUUID()), "Sauté de protéines", false);

        // Act
        List<VarianteServieVue> lues = variantes().variantes(new LocataireId(UUID.randomUUID()), List.of(demande(recette, Map.of())));

        // Assert
        assertThat(lues).extracting(VarianteServieVue::etat).containsExactly(VarianteServieVue.Etat.SANS_VERSION_ACTIVE);
    }

    @Test
    default void doitExigerUneCompositionSeulementPourUneVarianteApplicable() {
        // Arrange
        DemandeVarianteVue demande = new DemandeVarianteVue(UUID.randomUUID(), Map.of());

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> new VarianteServieVue(demande, VarianteServieVue.Etat.APPLICABLE, Optional.empty()));
    }
}
