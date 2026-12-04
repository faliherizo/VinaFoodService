package ca.vinaitsolution.vinafoodservice.prevision.domaine.service;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionCorrectionEcarts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurExplicatif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Intervalle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Recommandation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Prévision d'un repas (VF-16, CA-8) : la stratégie choisie, puis les facteurs déclarés qui couvrent le jour. La prévision et son
 * intervalle sont multipliés par (1 + somme des effets / 100), bornés à 0 ; chaque facteur publie son effet en personnes. Quand la
 * borne s'applique (effets cumulés sous −100 %), les effets publiés sont ramenés au prorata pour que leur somme explique encore
 * le chiffre (ADR 0104). Les effets s'appliquent à la valeur arrondie de la stratégie : le chiffre expliqué est celui affiché.
 */
public final class PrevisionPresence {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);
    /** Effet cumulé le plus bas retenu : −100 % ramène la prévision à 0, jamais en dessous. */
    private static final int BORNE = -100;

    private PrevisionPresence() {
    }

    public static Recommandation prevoir(PolitiquePrevision strategie, ContextePrevision contexte, List<FacteurPrevision> facteurs) {
        Recommandation base = strategie.prevoir(contexte);
        if (facteurs.isEmpty()) {
            return base;
        }
        int sommeEffets = facteurs.stream().mapToInt(facteur -> facteur.effet().valeur()).sum();
        int sommeRetenue = Math.max(sommeEffets, BORNE);
        BigDecimal multiplicateur = BigDecimal.ONE.add(BigDecimal.valueOf(sommeRetenue).divide(CENT));
        BigDecimal prorata = sommeRetenue == sommeEffets ? BigDecimal.ONE
                : BigDecimal.valueOf(sommeRetenue).divide(BigDecimal.valueOf(sommeEffets), MathContext.DECIMAL64);
        Intervalle intervalle = new Intervalle(applique(base.intervalle().minimum(), multiplicateur),
                applique(base.intervalle().maximum(), multiplicateur));
        Stream<FacteurExplicatif> declares = facteurs.stream().map(facteur -> explique(facteur, base.valeur(), prorata));
        return new Recommandation(applique(base.valeur(), multiplicateur), intervalle, base.strategie(), base.repli(),
                Stream.concat(base.facteurs().stream(), declares).toList());
    }

    private static int applique(int valeur, BigDecimal multiplicateur) {
        return PolitiquePrevisionCorrectionEcarts.arrondi(BigDecimal.valueOf(valeur).multiply(multiplicateur));
    }

    private static FacteurExplicatif explique(FacteurPrevision facteur, int base, BigDecimal prorata) {
        BigDecimal effet = BigDecimal.valueOf(facteur.effet().valeur());
        int personnes = PolitiquePrevisionCorrectionEcarts.arrondi(BigDecimal.valueOf(base).multiply(effet).multiply(prorata)
                .divide(CENT));
        return new FacteurExplicatif(facteur.nature().nature().source(), Optional.of(facteur.nature().type().valeur()),
                facteur.description().valeur(), effet, personnes);
    }
}
