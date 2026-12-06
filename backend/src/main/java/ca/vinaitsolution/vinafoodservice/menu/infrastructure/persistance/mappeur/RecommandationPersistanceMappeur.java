package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.DecisionRecommandationJpa;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** Décision sur une recommandation ↔ ligne de {@code menu.decision_recommandation} (ADR 0143). */
public final class RecommandationPersistanceMappeur {

    private RecommandationPersistanceMappeur() {
    }

    public static DecisionRecommandationJpa enregistrement(DecisionRecommandation decision) {
        Proposition proposition = decision.proposition();
        List<String> codes = new ArrayList<>();
        List<String> valeurs = new ArrayList<>();
        proposition.facteurs().forEach(facteur -> {
            codes.add(facteur.code());
            valeurs.add(facteur.valeur());
        });
        DecisionRecommandationJpa.Proposee proposee = new DecisionRecommandationJpa.Proposee(proposition.strategie().valeur(),
                proposition.repas().repas().jour(), proposition.repas().repas().typeRepas().valeur(), proposition.repas().date(),
                proposition.remplace().map(RecetteId::valeur).orElse(null), decision.noms().remplace().orElse(null),
                proposition.propose().valeur(), decision.noms().propose(), proposition.surplus().orElse(null), proposition.gain(), codes,
                valeurs);
        DecisionRecommandationJpa.Verdict verdict = new DecisionRecommandationJpa.Verdict(decision.verdict().decision().name(),
                decision.verdict().motif().map(motif -> motif.valeur()).orElse(null), decision.versionCycle(),
                decision.verdict().acte().par().sujet(), decision.verdict().acte().le());
        return new DecisionRecommandationJpa(new DecisionRecommandationJpa.Cle(decision.locataire().valeur(), decision.id().valeur()),
                decision.cycle().valeur(), proposition.cle(), new DecisionRecommandationJpa.Contenu(proposee, verdict));
    }

    public static DecisionRecommandationVue vue(DecisionRecommandationJpa ligne) {
        DecisionRecommandationJpa.Proposee proposee = ligne.proposee();
        DecisionRecommandationJpa.Verdict verdict = ligne.verdict();
        List<Facteur> facteurs = IntStream.range(0, proposee.facteursCodes().size())
                .mapToObj(rang -> new Facteur(proposee.facteursCodes().get(rang), proposee.facteursValeurs().get(rang))).toList();
        return new DecisionRecommandationVue(ligne.id(), proposee.strategie(), verdict.decision(),
                new DecisionRecommandationVue.Repas(proposee.jour(), proposee.typeRepasId(), proposee.dateService()),
                new DecisionRecommandationVue.Mets(Optional.ofNullable(proposee.remplaceId()), Optional.ofNullable(proposee.remplaceNom()),
                        proposee.proposeId(), proposee.proposeNom(), Optional.ofNullable(proposee.surplusId())),
                Optional.ofNullable(verdict.motif()), facteurs,
                new DecisionRecommandationVue.Trace(verdict.versionCycle(), verdict.decidePar(), verdict.decideLe()));
    }
}
