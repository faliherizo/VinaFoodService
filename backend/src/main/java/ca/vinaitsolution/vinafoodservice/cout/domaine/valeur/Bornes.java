package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Bornes du coût par portion d'un type de plat (EF-12) : {@value #CENTS} décimales, {@code 0,01 ≤ basse < haute ≤ 10 000}. Les
 * bornes elles-mêmes sont neutres : seul un coût strictement sous la basse ou au-dessus de la haute est classé autrement.
 */
public record Bornes(BigDecimal basse, BigDecimal haute) {

    public static final String BORNE_INVALIDE = "cout.bornes.borne-invalide";
    public static final String ORDRE = "cout.bornes.ordre";
    static final String BASSE = "borneBasse";
    static final String HAUTE = "borneHaute";
    private static final int CENTS = 2;
    private static final BigDecimal MAXIMUM = new BigDecimal("10000");

    public Bornes {
        List<ErreurChamp> erreurs = erreurs(Optional.ofNullable(basse), Optional.ofNullable(haute));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        basse = basse.setScale(CENTS);
        haute = haute.setScale(CENTS);
    }

    /** Bornes saisies : chaque borne absente ou invalide est refusée sur son champ, l'ordre sur {@code borneHaute}. */
    public static Bornes saisies(Optional<BigDecimal> basse, Optional<BigDecimal> haute) {
        return new Bornes(basse.orElse(null), haute.orElse(null));
    }

    public IntervalleCout classer(BigDecimal coutParPortion) {
        if (coutParPortion.compareTo(basse) < 0) {
            return IntervalleCout.MOINS_CHER;
        }
        return coutParPortion.compareTo(haute) > 0 ? IntervalleCout.PLUS_CHER : IntervalleCout.NEUTRE;
    }

    /** Erreurs d'une saisie de bornes, toutes à la fois : chaque borne invalide sur son champ, l'ordre sur {@code borneHaute}. */
    public static List<ErreurChamp> erreurs(Optional<BigDecimal> basse, Optional<BigDecimal> haute) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        boolean basseValide = estValide(basse);
        boolean hauteValide = estValide(haute);
        if (!basseValide) {
            erreurs.add(new ErreurChamp(BASSE, BORNE_INVALIDE));
        }
        if (!hauteValide) {
            erreurs.add(new ErreurChamp(HAUTE, BORNE_INVALIDE));
        }
        if (basseValide && hauteValide && basse.orElseThrow().compareTo(haute.orElseThrow()) >= 0) {
            erreurs.add(new ErreurChamp(HAUTE, ORDRE));
        }
        return erreurs;
    }

    private static boolean estValide(Optional<BigDecimal> borne) {
        return borne.filter(valeur -> valeur.signum() > 0 && valeur.compareTo(MAXIMUM) <= 0
                && valeur.stripTrailingZeros().scale() <= CENTS).isPresent();
    }
}
