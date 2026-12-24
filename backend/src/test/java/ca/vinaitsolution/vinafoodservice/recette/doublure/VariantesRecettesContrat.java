package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

/**
 * Contrat du port publié des variantes (VF-88, EF-02), exécuté contre la doublure de lecture et contre PostgreSQL (LSP) : la composition
 * effective d'une version, telle que la fiche la calcule, sans rien enregistrer.
 */
public interface VariantesRecettesContrat {

    RecetteRepository recettes();

    VariantesRecettes variantes();

    /** Le même port pour un utilisateur qui ne lit pas le bottin. */
    VariantesRecettes variantesSansLecture();

    /** Gabarit « Sauté de protéines » dont la version 1 est active ; un brouillon 2 sans lait si demandé. */
    private Recette gabarit(LocataireId locataire, boolean avecBrouillon) {
        Recette recette = RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), "Sauté de protéines");
        recettes().ajouter(recette);
        Recette active = recette.modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1));
        Recette finale = avecBrouillon ? active.ouvrirVersion(RecetteFabrique.modification(2))
                .modifierBrouillon(RecetteFabrique.sansLait(), RecetteFabrique.modification(3)) : active;
        recettes().mettreAJour(finale, VersionAgregat.INITIALE);
        return finale;
    }

    private static VariantesRecettes.Demande demande(Recette recette, int numero, Map<Integer, UUID> choix) {
        return new VariantesRecettes.Demande(recette.id().valeur(), numero, choix);
    }

    @Test
    default void doitRendreLaCompositionPrevueSansChoix() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, false);

        // Act
        Optional<CompositionRecetteVue> variante = variantes().variante(locataire, demande(recette, 1, Map.of()));

        // Assert
        assertThat(variante).get().satisfies(composition -> {
            assertThat(composition.id()).isEqualTo(recette.id().valeur());
            assertThat(composition.nom()).isEqualTo("Sauté de protéines");
            assertThat(composition.typePlatId()).isEqualTo(RecetteFabrique.CASSEROLE.valeur());
            assertThat(composition.version()).isEqualTo(1);
            assertThat(composition.portionsBase()).isEqualTo(10);
            assertThat(composition.lignes()).extracting(LigneCompositionVue::rang, LigneCompositionVue::denreeId,
                    LigneCompositionVue::quantite, LigneCompositionVue::uniteId).containsExactly(
                    tuple(1, RecetteFabrique.POULET.valeur(), new BigDecimal("1.5"), RecetteFabrique.KG.valeur()),
                    tuple(2, RecetteFabrique.LAIT.valeur(), new BigDecimal("500"), RecetteFabrique.ML.valeur()),
                    tuple(3, RecetteFabrique.FARINE.valeur(), new BigDecimal("0.06"), RecetteFabrique.KG.valeur()));
        });
    }

    @Test
    default void doitRemplacerLaComposanteChoisieParSonSubstitutASaQuantite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, false);

        // Act
        Optional<CompositionRecetteVue> variante = variantes().variante(locataire,
                demande(recette, 1, Map.of(1, RecetteFabrique.TOFU.valeur())));

        // Assert
        assertThat(variante).get().extracting(CompositionRecetteVue::lignes).asInstanceOf(LIST).first()
                .isEqualTo(new LigneCompositionVue(1, RecetteFabrique.TOFU.valeur(), new BigDecimal("1.2"), RecetteFabrique.KG.valeur()));
    }

    @Test
    default void doitGarderLaLigneQuandLaDenreePrevueEstChoisie() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, false);

        // Act
        Optional<CompositionRecetteVue> variante = variantes().variante(locataire,
                demande(recette, 1, Map.of(1, RecetteFabrique.POULET.valeur())));

        // Assert
        assertThat(variante).get().extracting(composition -> composition.lignes().getFirst().denreeId())
                .isEqualTo(RecetteFabrique.POULET.valeur());
    }

    @Test
    default void doitLireLaVersionDemandeeEtNonLActive() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, true);

        // Act
        Optional<CompositionRecetteVue> brouillon = variantes().variante(locataire, demande(recette, 2, Map.of()));

        // Assert
        assertThat(brouillon).get().satisfies(composition -> {
            assertThat(composition.version()).isEqualTo(2);
            assertThat(composition.lignes()).extracting(LigneCompositionVue::denreeId)
                    .containsExactly(RecetteFabrique.POULET.valeur(), RecetteFabrique.FARINE.valeur());
        });
    }

    @Test
    default void doitRefuserUneDenreeQuiNEstPasUnSubstitutDeclare() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, false);
        VariantesRecettes.Demande demande = demande(recette, 1, Map.of(2, RecetteFabrique.TOFU.valeur()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> variantes().variante(locataire, demande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.non-prevue"));
    }

    @Test
    default void doitRefuserUnRangAbsentDeLaVersion() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, false);
        VariantesRecettes.Demande demande = demande(recette, 1, Map.of(4, RecetteFabrique.TOFU.valeur()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> variantes().variante(locataire, demande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("substitution", "recette.substitution.rang-invalide"));
    }

    @Test
    default void doitRendreVideUneVersionInconnue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, false);

        // Act
        Optional<CompositionRecetteVue> variante = variantes().variante(locataire, demande(recette, 9, Map.of()));

        // Assert
        assertThat(variante).isEmpty();
    }

    @Test
    default void doitRendreVideLaRecetteDUnAutreTenant() {
        // Arrange
        Recette recette = gabarit(new LocataireId(UUID.randomUUID()), false);

        // Act
        Optional<CompositionRecetteVue> variante = variantes().variante(new LocataireId(UUID.randomUUID()), demande(recette, 1, Map.of()));

        // Assert
        assertThat(variante).isEmpty();
    }

    @Test
    default void doitTaireLaCompositionAQuiNeLitPasLeBottinAvantDeValiderLesChoix() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = gabarit(locataire, true);

        // Act
        Optional<CompositionRecetteVue> variante = variantesSansLecture().variante(locataire,
                demande(recette, 2, Map.of(4, RecetteFabrique.TOFU.valeur())));

        // Assert
        assertThat(variante).isEmpty();
    }

    @Test
    default void doitExigerLaRecetteDeLaDemande() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new VariantesRecettes.Demande(null, 1, Map.of()));
    }
}
