package ca.vinaitsolution.vinafoodservice.cout.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.recette.adaptateur.CompositionsCoutAdaptateur;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.LigneCompositionVue;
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
    private final CompositionsCoutAdaptateur compositions = new CompositionsCoutAdaptateur(bottin, variantes);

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
}
