package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Débours constaté sur une facture (EF-51) : date du paiement (au plus aujourd'hui), montant positif au cent (au plus 10 000 000 $) et
 * référence facultative du paiement (au plus 40 caractères). Toutes les erreurs sont rendues ensemble.
 */
public record SaisieDebours(LocalDate date, BigDecimal montant, Optional<String> reference) {

    public static final String DATE_INVALIDE = "finance.debours.date-invalide";
    public static final String MONTANT_INVALIDE = "finance.debours.montant-invalide";
    public static final String REFERENCE_INVALIDE = "finance.debours.reference-invalide";
    private static final BigDecimal MAXIMUM = new BigDecimal("10000000");
    private static final int REFERENCE_MAX = 40;

    /** Saisie brute et jour de la saisie. */
    public record Brute(Optional<LocalDate> date, Optional<BigDecimal> montant, Optional<String> reference, LocalDate aujourdhui) {
    }

    /** @throws ValidationEchouee sur {@code date}, {@code montant} et {@code reference}, ensemble */
    public static SaisieDebours lire(Brute brute) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (brute.date().filter(jour -> !jour.isAfter(brute.aujourdhui())).isEmpty()) {
            erreurs.add(new ErreurChamp("date", DATE_INVALIDE));
        }
        if (brute.montant().filter(SaisieDebours::estMontantValide).isEmpty()) {
            erreurs.add(new ErreurChamp("montant", MONTANT_INVALIDE));
        }
        Optional<String> reference = brute.reference().map(String::strip).filter(texte -> !texte.isEmpty());
        if (reference.filter(texte -> texte.length() > REFERENCE_MAX).isPresent()) {
            erreurs.add(new ErreurChamp("reference", REFERENCE_INVALIDE));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return new SaisieDebours(brute.date().orElseThrow(), brute.montant().orElseThrow(), reference);
    }

    private static boolean estMontantValide(BigDecimal montant) {
        return montant.signum() > 0 && montant.compareTo(MAXIMUM) <= 0
                && montant.stripTrailingZeros().scale() <= Valorisation.DECIMALES_MONTANT;
    }
}
