package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;

/**
 * Durée de conservation d'un produit congelé (EF-44 ; ADR 0133) : une valeur du référentiel du tenant dont le code est une période
 * ISO 8601 (« P3M », « P14D », « P1Y »), positive et d'au plus 24 mois. Le libellé de la valeur reste celui du tenant.
 */
public record DureeConservation(Period periode) {

    public static final String DUREE_INCONNUE = "inventaire.duree.inconnue";
    static final int MOIS_MAXIMUM = 24;
    /** Repère arbitraire, pour comparer des périodes mêlant mois et jours. */
    private static final LocalDate REPERE = LocalDate.of(2000, 1, 1);

    /** @throws ValidationEchouee sur {@code dureeId} pour une période nulle, négative ou de plus de 24 mois */
    public DureeConservation {
        Objects.requireNonNull(periode, "periode");
        if (!estAdmise(periode)) {
            throw ValidationEchouee.surLeChamp("dureeId", DUREE_INCONNUE);
        }
    }

    /** La durée que le code écrit, s'il est une période ISO 8601 admise ; vide sinon. */
    public static Optional<DureeConservation> lire(String code) {
        try {
            Period periode = Period.parse(code);
            return estAdmise(periode) ? Optional.of(new DureeConservation(periode)) : Optional.empty();
        } catch (DateTimeParseException illisible) {
            return Optional.empty();
        }
    }

    /** Date limite d'utilisation : le jour de la congélation plus la durée. */
    public LocalDate limite(LocalDate congeleLe) {
        return congeleLe.plus(periode);
    }

    private static boolean estAdmise(Period periode) {
        return !periode.isNegative() && !periode.isZero() && !REPERE.plus(periode).isAfter(REPERE.plusMonths(MOIS_MAXIMUM));
    }
}
