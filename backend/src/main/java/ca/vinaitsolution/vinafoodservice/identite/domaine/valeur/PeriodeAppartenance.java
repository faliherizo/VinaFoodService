package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Période {@code [debut, fin)} d'une appartenance (ADR 0201) : le jour de fin n'en fait plus partie, comme la fin d'une affectation
 * (ADR 0101) ; sans fin, elle est en cours. Jamais vide.
 */
public record PeriodeAppartenance(LocalDate debut, Optional<LocalDate> fin) {

    public PeriodeAppartenance {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        if (fin.filter(jour -> !jour.isAfter(debut)).isPresent()) {
            throw new IllegalArgumentException("Période d'appartenance vide");
        }
    }

    /** En cours depuis ce jour. */
    public static PeriodeAppartenance depuis(LocalDate debut) {
        return new PeriodeAppartenance(debut, Optional.empty());
    }

    public boolean estEnCours() {
        return fin.isEmpty();
    }

    /** Ce jour est-il compris dans la période (début inclus, fin exclue) ? */
    public boolean couvre(LocalDate jour) {
        return !jour.isBefore(debut) && fin.map(jour::isBefore).orElse(true);
    }

    /** La période n'a-t-elle couru, au plus, que ce jour (ouverte ce jour-là ou après) ? */
    public boolean commenceAuPlusTot(LocalDate jour) {
        return !debut.isBefore(jour);
    }

    /** La même période, terminée ce jour. */
    public PeriodeAppartenance termineeLe(LocalDate jour) {
        return new PeriodeAppartenance(debut, Optional.of(jour));
    }
}
