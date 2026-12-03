package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Période d'effet : du premier jour inclus à la date de fin exclue (en vigueur tant qu'elle n'est pas close). */
public record PeriodeEffet(LocalDate effetDu, Optional<LocalDate> effetAu) {

    public PeriodeEffet {
        Objects.requireNonNull(effetDu, "effetDu");
        Objects.requireNonNull(effetAu, "effetAu");
    }

    public static PeriodeEffet ouverteLe(LocalDate debut) {
        return new PeriodeEffet(debut, Optional.empty());
    }

    public boolean estClose() {
        return effetAu.isPresent();
    }

    public boolean estEnVigueurLe(LocalDate jour) {
        return !jour.isBefore(effetDu) && effetAu.map(jour::isBefore).orElse(true);
    }

    public PeriodeEffet closeLe(LocalDate fin) {
        return new PeriodeEffet(effetDu, Optional.of(fin));
    }
}
