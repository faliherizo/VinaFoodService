package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueIngredientsCommuns;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.DecisionRecommandationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionProposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionRecommandationId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.DecisionsRecommandationContrat;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RecommandationFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Décisions sur les recommandations contre PostgreSQL (RLS forcée, clé unique par cycle), même contrat que la doublure. */
class DecisionRecommandationRepositoryAdaptateurTest extends IntegrationPostgres implements DecisionsRecommandationContrat {

    @Autowired
    private DecisionRecommandationRepository decisions;

    @Autowired
    private DecisionsRecommandationLecture lecture;

    @Override
    public DecisionRecommandationRepository decisions() {
        return decisions;
    }

    @Override
    public DecisionsRecommandationLecture lecture() {
        return lecture;
    }

    @Override
    public CycleId cycle(LocataireId locataire) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat)
                VALUES (:t, :id, gen_random_uuid(), 'Cycle d''essai', 7, DATE '2026-12-07', 'BROUILLON')
                """).param("t", locataire.valeur()).param("id", id).update();
        return new CycleId(id);
    }

    @Test
    void doitDirePerimeeLaDecisionDUnCycleDisparu() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Proposition proposition = new Proposition(PolitiqueIngredientsCommuns.CODE, new RepasDate(RecommandationFabrique.DEBUT,
                new RepasDuCycle(1, CompositionFabrique.typeRepas())), Optional.empty(), CompositionFabrique.recette(), Optional.empty(),
                BigDecimal.ONE, List.of());
        DecisionRecommandation orpheline = new DecisionRecommandation(new DecisionRecommandationId(UUID.randomUUID()), locataire,
                new CycleId(UUID.randomUUID()), proposition, new DecisionRecommandation.NomsMets(Optional.empty(), "Ragoût"),
                new DecisionRecommandation.Verdict(DecisionProposition.ACCEPTEE, Optional.empty(),
                        new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT)), 1);

        // Act & Assert
        assertThatThrownBy(() -> decisions.ajouter(orpheline)).isInstanceOf(PropositionPerimee.class);
    }
}
