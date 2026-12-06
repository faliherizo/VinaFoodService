package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionProposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionRecommandationId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;

import java.util.Objects;
import java.util.Optional;

/**
 * Décision enregistrée sur une recommandation (ADR 0104, 0143) : la proposition telle qu'elle a été présentée — repas, mets, facteurs
 * —, acceptée ou refusée, par qui et quand, et la version du cycle qui en résulte. Écriture en ajout seul : une décision ne se modifie
 * pas. Un refus exige un motif, qui alimente la stratégie (la proposition n'est plus proposée).
 */
public record DecisionRecommandation(DecisionRecommandationId id, LocataireId locataire, CycleId cycle, Proposition proposition,
                                     NomsMets noms, Verdict verdict, long versionCycle) {

    /** Noms du mets remplacé (absent : ajout) et du mets proposé au moment de la décision : la décision reste lisible ensuite. */
    public record NomsMets(Optional<String> remplace, String propose) {

        public NomsMets {
            Objects.requireNonNull(remplace, "remplace");
            Objects.requireNonNull(propose, "propose");
        }
    }

    public static final String MOTIF_REQUIS = "menu.recommandation.motif-requis";

    /** Décision, motif (exigé pour un refus) et acte. */
    public record Verdict(DecisionProposition decision, Optional<Motif> motif, Acte acte) {

        public Verdict {
            Objects.requireNonNull(decision, "decision");
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(acte, "acte");
            if (decision == DecisionProposition.REFUSEE && motif.isEmpty()) {
                throw ValidationEchouee.surLeChamp("motif", MOTIF_REQUIS);
            }
        }
    }

    public DecisionRecommandation {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(proposition, "proposition");
        Objects.requireNonNull(noms, "noms");
        Objects.requireNonNull(verdict, "verdict");
    }

    /** Une acceptation d'une proposition non datée modifie le repas du cycle ; un réemploi daté ou un refus ne le modifie pas. */
    public boolean modifieLeCycle() {
        return verdict.decision() == DecisionProposition.ACCEPTEE && !proposition.estDatee();
    }
}
