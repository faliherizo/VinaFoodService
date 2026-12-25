package ca.vinaitsolution.vinafoodservice.cout.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteDemandeeVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.VarianteServieLueVue;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur.CompositionsCoutAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DemandeVarianteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.GabaritActifVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;
import ca.vinaitsolution.vinafoodservice.recette.doublure.CompositionsRecettesFixes;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Recettes nommées lues par leurs identifiants dans le bottin publié (VF-08, ADR 0121) : une seule lecture, aucune page parcourue,
 * composition traduite telle quelle ; rien n'est lu sans recette demandée.
 */
class CompositionsCoutAdaptateurTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID TYPE = UUID.randomUUID();
    private static final UUID FARINE = UUID.randomUUID();
    private static final UUID KG = UUID.randomUUID();

    private final CompositionRecetteVue crepes = new CompositionRecetteVue(UUID.randomUUID(), "Crêpes", TYPE, 2, 10,
            List.of(new LigneCompositionVue(1, FARINE, new BigDecimal("0.25"), KG)));
    private final CompositionRecetteVue soupe = new CompositionRecetteVue(UUID.randomUUID(), "Soupe", TYPE, 1, 20, List.of());
    private final CompositionsRecettesFixes bottin = new CompositionsRecettesFixes(List.of(soupe, crepes));
    private final List<VariantesRecettes.Demande> demandes = new ArrayList<>();
    private final VariantesRecettes variantes = (locataire, demande) -> {
        demandes.add(demande);
        return demande.recette().equals(crepes.id()) ? Optional.of(crepes) : Optional.empty();
    };
    private final List<List<DemandeVarianteVue>> servies = new ArrayList<>();
    private final VariantesServies variantesServies = new VariantesServies() {
        @Override
        public Map<UUID, GabaritActifVue> gabarits(LocataireId locataire, Set<UUID> recettes) {
            return Map.of();
        }

        @Override
        public List<VarianteServieVue> variantes(LocataireId locataire, List<DemandeVarianteVue> demandes) {
            servies.add(demandes);
            return demandes.stream().map(demande -> demande.recette().equals(crepes.id())
                    ? new VarianteServieVue(demande, VarianteServieVue.Etat.APPLICABLE, Optional.of(crepes))
                    : new VarianteServieVue(demande, VarianteServieVue.Etat.NON_PREVUE, Optional.empty())).toList();
        }
    };
    private final CompositionsCoutAdaptateur compositions = new CompositionsCoutAdaptateur(bottin, variantes, variantesServies);

    @Test
    void doitLireLesRecettesDemandeesEnUneLectureParIdentifiants() {
        // Arrange
        UUID inconnue = UUID.randomUUID();

        // Act
        List<CompositionVue> lues = compositions.desRecettes(LOCATAIRE, Set.of(soupe.id(), crepes.id(), inconnue));

        // Assert
        assertThat(lues).containsExactly(new CompositionVue(crepes.id(), "Crêpes", TYPE, 2, 10,
                List.of(new CompositionVue.Ingredient(1, FARINE, new BigDecimal("0.25"), KG))),
                new CompositionVue(soupe.id(), "Soupe", TYPE, 1, 20, List.of()));
        assertThat(bottin.lecturesParIdentifiants()).containsExactly(Set.of(soupe.id(), crepes.id(), inconnue));
    }

    @Test
    void doitNeRienLireSansRecetteDemandee() {
        // Act
        List<CompositionVue> lues = compositions.desRecettes(LOCATAIRE, Set.of());

        // Assert
        assertThat(lues).isEmpty();
        assertThat(bottin.lecturesParIdentifiants()).isEmpty();
    }

    @Test
    void doitTransmettreLaVarianteDemandeeAuBottinEtTraduireSaComposition() {
        // Arrange
        UUID tofu = UUID.randomUUID();
        CompositionsCout.Variante variante = new CompositionsCout.Variante(crepes.id(), 2, Map.of(1, tofu));

        // Act
        Optional<CompositionVue> lue = compositions.variante(LOCATAIRE, variante);

        // Assert
        assertThat(lue).contains(new CompositionVue(crepes.id(), "Crêpes", TYPE, 2, 10,
                List.of(new CompositionVue.Ingredient(1, FARINE, new BigDecimal("0.25"), KG))));
        assertThat(demandes).containsExactly(new VariantesRecettes.Demande(crepes.id(), 2, Map.of(1, tofu)));
    }

    @Test
    void doitNeRienRendrePourUneVarianteInconnueDuBottin() {
        // Arrange
        CompositionsCout.Variante variante = new CompositionsCout.Variante(soupe.id(), 1, Map.of());

        // Act
        Optional<CompositionVue> lue = compositions.variante(LOCATAIRE, variante);

        // Assert
        assertThat(lue).isEmpty();
    }

    @Test
    void doitRelireLesVariantesServiesEnUneDemandeEtTraduireLeurEtat() {
        // Arrange
        UUID tofu = UUID.randomUUID();
        List<VarianteDemandeeVue> demandees = List.of(new VarianteDemandeeVue(crepes.id(), Map.of(1, tofu)),
                new VarianteDemandeeVue(soupe.id(), Map.of(1, tofu)));

        // Act
        List<VarianteServieLueVue> lues = compositions.variantesServies(LOCATAIRE, demandees);

        // Assert
        assertThat(lues).extracting(VarianteServieLueVue::variante).containsExactlyElementsOf(demandees);
        assertThat(lues).extracting(VarianteServieLueVue::etat).containsExactly(VarianteServieLueVue.Etat.APPLICABLE,
                VarianteServieLueVue.Etat.NON_PREVUE);
        assertThat(lues.getFirst().composition()).contains(new CompositionVue(crepes.id(), "Crêpes", TYPE, 2, 10,
                List.of(new CompositionVue.Ingredient(1, FARINE, new BigDecimal("0.25"), KG))));
        assertThat(servies).containsExactly(List.of(new DemandeVarianteVue(crepes.id(), Map.of(1, tofu)),
                new DemandeVarianteVue(soupe.id(), Map.of(1, tofu))));
    }

    @Test
    void doitNeRienLireSansVarianteServie() {
        // Act
        List<VarianteServieLueVue> lues = compositions.variantesServies(LOCATAIRE, List.of());

        // Assert
        assertThat(lues).isEmpty();
        assertThat(servies).isEmpty();
    }
}
