package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueIngredientsCommuns;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueReemploiSurplus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.DecisionRecommandationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionProposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionRecommandationId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat des décisions sur les recommandations (écriture en ajout seul et lectures), contre la doublure et PostgreSQL (LSP). */
public interface DecisionsRecommandationContrat {

    DecisionRecommandationRepository decisions();

    DecisionsRecommandationLecture lecture();

    /** Cycle existant de ce tenant (la décision le référence). */
    CycleId cycle(LocataireId locataire);

    @Test
    default void doitRelireLesDecisionsDuCycleLaPlusRecenteDAbord() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        DecisionRecommandation ancienne = decision(locataire, cycle, Optional.empty(), Instant.parse("2026-12-01T10:00:00Z"));
        DecisionRecommandation recente = decision(locataire, cycle, Optional.of(UUID.randomUUID()), Instant.parse("2026-12-02T10:00:00Z"));
        decisions().ajouter(ancienne);
        decisions().ajouter(recente);

        // Act
        Page<DecisionRecommandationVue> page = lecture().decisions(locataire, cycle, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(DecisionRecommandationVue::id).containsExactly(recente.id().valeur(), ancienne.id().valeur());
        assertThat(page.elements().getFirst()).satisfies(vue -> {
            assertThat(vue.decision()).isEqualTo("REFUSEE");
            assertThat(vue.motif()).contains("Servi trop souvent");
            assertThat(vue.mets().remplaceNom()).contains("Sauté");
            assertThat(vue.mets().proposeNom()).isEqualTo("Ragoût");
            assertThat(vue.facteurs()).containsExactly(new Facteur("denreesPartagees", "2"), new Facteur("reglesRespectees", "true"));
            assertThat(vue.trace().versionCycle()).isEqualTo(3);
            assertThat(vue.trace().decidePar()).isEqualTo(CompositionFabrique.CHEF.sujet());
        });
    }

    @Test
    default void doitRelireLesClesDecideesDuCycleSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        DecisionRecommandation decision = decision(locataire, cycle, Optional.empty(), CompositionFabrique.MAINTENANT);
        decisions().ajouter(decision);

        // Act
        Set<String> cles = lecture().cles(locataire, cycle);

        // Assert
        assertThat(cles).containsExactly(decision.proposition().cle());
    }

    @Test
    default void doitRefuserUnePropositionDejaDecidee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        DecisionRecommandation decision = decision(locataire, cycle, Optional.empty(), CompositionFabrique.MAINTENANT);
        decisions().ajouter(decision);
        DecisionRecommandation encore = new DecisionRecommandation(new DecisionRecommandationId(UUID.randomUUID()), locataire, cycle,
                decision.proposition(), decision.noms(), decision.verdict(), 3);

        // Act & Assert
        assertThatThrownBy(() -> decisions().ajouter(encore)).isInstanceOf(PropositionPerimee.class);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        decisions().ajouter(decision(locataire, cycle, Optional.empty(), CompositionFabrique.MAINTENANT));

        // Act
        Set<String> cles = lecture().cles(new LocataireId(UUID.randomUUID()), cycle);

        // Assert
        assertThat(cles).isEmpty();
    }

    @Test
    default void doitRelireLaDerniereDecisionDuReemploiDeChaqueSurplus() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CycleId cycle = cycle(locataire);
        UUID surplus = UUID.randomUUID();
        DecisionRecommandation ancienne = decision(locataire, cycle, Optional.of(surplus), Instant.parse("2026-12-01T10:00:00Z"));
        DecisionRecommandation recente = decision(locataire, cycle(locataire), Optional.of(surplus), Instant.parse("2026-12-02T10:00:00Z"));
        decisions().ajouter(ancienne);
        decisions().ajouter(recente);

        // Act
        Map<UUID, DecisionRecommandationVue> reemplois = lecture().reemplois(locataire, Set.of(surplus, UUID.randomUUID()));

        // Assert
        assertThat(reemplois).containsOnlyKeys(surplus);
        assertThat(reemplois.get(surplus).id()).isEqualTo(recente.id().valeur());
    }

    @Test
    default void doitNeRienRelireDesReemploisSansSurplusDemande() {
        // Act
        Map<UUID, DecisionRecommandationVue> reemplois = lecture().reemplois(new LocataireId(UUID.randomUUID()), Set.of());

        // Assert
        assertThat(reemplois).isEmpty();
    }

    /** Remplacement du sauté par le ragoût, accepté ; réemploi d'un surplus refusé avec motif, s'il est donné. */
    private static DecisionRecommandation decision(LocataireId locataire, CycleId cycle, Optional<UUID> surplus, Instant le) {
        Proposition proposition = new Proposition(surplus.isPresent() ? PolitiqueReemploiSurplus.CODE : PolitiqueIngredientsCommuns.CODE,
                new RepasDate(RecommandationFabrique.DEBUT, new RepasDuCycle(1, CompositionFabrique.typeRepas())),
                Optional.of(CompositionFabrique.recette()), CompositionFabrique.recette(), surplus, new BigDecimal("1.5"),
                List.of(new Facteur("denreesPartagees", "2"), new Facteur("reglesRespectees", "true")));
        DecisionProposition verdict = surplus.isPresent() ? DecisionProposition.REFUSEE : DecisionProposition.ACCEPTEE;
        return new DecisionRecommandation(new DecisionRecommandationId(UUID.randomUUID()), locataire, cycle, proposition,
                new DecisionRecommandation.NomsMets(Optional.of("Sauté"), "Ragoût"), new DecisionRecommandation.Verdict(verdict,
                surplus.map(id -> new Motif("Servi trop souvent")), new Acte(CompositionFabrique.CHEF, le)), 3);
    }
}
