package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurExplicatif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Intervalle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Observation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Recommandation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourceFacteur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Stratégie {@code correction-ecarts} (VF-16, CA-7) : le prévu par les contingents, corrigé du ratio moyen réel / prévu observé
 * sur l'historique du même repas ; l'intervalle s'étend d'un écart type des ratios. Avec trop peu d'observations, elle se
 * replie sur les contingents et le dit.
 */
public final class PolitiquePrevisionCorrectionEcarts implements PolitiquePrevision {

    private static final MathContext PRECISION = MathContext.DECIMAL64;
    private static final int DECIMALES_RATIO = 2;

    @Override
    public CodeStrategie code() {
        return CodeStrategie.CORRECTION_ECARTS;
    }

    @Override
    public Recommandation prevoir(ContextePrevision contexte) {
        List<BigDecimal> ratios = contexte.historique().stream().filter(observation -> observation.prevu() > 0)
                .map(PolitiquePrevisionCorrectionEcarts::ratio).toList();
        if (ratios.size() < contexte.minimum().valeur()) {
            return PolitiquePrevisionContingents.prevoir(contexte.prevu(), true);
        }
        BigDecimal moyenne = moyenne(ratios);
        BigDecimal ecartType = ecartType(ratios, moyenne);
        BigDecimal prevu = BigDecimal.valueOf(contexte.prevu());
        int valeur = arrondi(prevu.multiply(moyenne));
        Intervalle intervalle = new Intervalle(Math.max(0, arrondi(prevu.multiply(moyenne.subtract(ecartType)))),
                arrondi(prevu.multiply(moyenne.add(ecartType))));
        FacteurExplicatif historique = new FacteurExplicatif(SourceFacteur.HISTORIQUE, Optional.empty(),
                String.valueOf(ratios.size()), moyenne.setScale(DECIMALES_RATIO, RoundingMode.HALF_UP), valeur - contexte.prevu());
        return new Recommandation(valeur, intervalle, code(), false,
                List.of(PolitiquePrevisionContingents.contingents(contexte.prevu()), historique));
    }

    public static int arrondi(BigDecimal valeur) {
        return valeur.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    private static BigDecimal ratio(Observation observation) {
        return BigDecimal.valueOf(observation.reel()).divide(BigDecimal.valueOf(observation.prevu()), PRECISION);
    }

    private static BigDecimal moyenne(List<BigDecimal> valeurs) {
        return valeurs.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(valeurs.size()), PRECISION);
    }

    /** Écart type de population : la fenêtre observée est toute la population connue. */
    private static BigDecimal ecartType(List<BigDecimal> valeurs, BigDecimal moyenne) {
        BigDecimal variance = moyenne(valeurs.stream().map(valeur -> valeur.subtract(moyenne).pow(2)).toList());
        return variance.sqrt(PRECISION);
    }
}
