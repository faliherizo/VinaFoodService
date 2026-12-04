package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurExplicatif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Intervalle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Recommandation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourceFacteur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Stratégie {@code contingents} (VF-16, CA-6) : la prévision vaut l'effectif des contingents présents, sans intervalle. */
public final class PolitiquePrevisionContingents implements PolitiquePrevision {

    @Override
    public CodeStrategie code() {
        return CodeStrategie.CONTINGENTS;
    }

    @Override
    public Recommandation prevoir(ContextePrevision contexte) {
        return prevoir(contexte.prevu(), false);
    }

    /** Recommandation fondée sur les seuls contingents ; {@code repli} dit qu'une autre stratégie s'y est rabattue. */
    static Recommandation prevoir(int prevu, boolean repli) {
        return new Recommandation(prevu, Intervalle.ponctuel(prevu), CodeStrategie.CONTINGENTS, repli, List.of(contingents(prevu)));
    }

    /** Facteur de base de toute prévision : les contingents présents selon les cédules. */
    static FacteurExplicatif contingents(int prevu) {
        return new FacteurExplicatif(SourceFacteur.CEDULES, Optional.empty(), "", BigDecimal.valueOf(prevu), prevu);
    }
}
