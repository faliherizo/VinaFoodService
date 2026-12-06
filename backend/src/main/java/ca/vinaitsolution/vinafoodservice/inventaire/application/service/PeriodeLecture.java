package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/** Jours du au (inclus) au fuseau du site → instants [du, au + 1[ ; au plus 366 jours, du au plus tard au. */
public final class PeriodeLecture {

    public static final String PERIODE_INVALIDE = "inventaire.periode.invalide";
    public static final int JOURS_MAX = 366;

    private PeriodeLecture() {
    }

    /** @throws ValidationEchouee sur {@code du} si du suit au ou si la période dépasse 366 jours */
    public static CriteresMouvements criteres(Optional<DenreeId> denree, Optional<LocalDate> du, Optional<LocalDate> au, ZoneId fuseau) {
        if (du.isPresent() && au.isPresent()
                && (du.get().isAfter(au.get()) || ChronoUnit.DAYS.between(du.get(), au.get()) >= JOURS_MAX)) {
            throw ValidationEchouee.surLeChamp("du", PERIODE_INVALIDE);
        }
        return new CriteresMouvements(denree, du.map(jour -> debut(jour, fuseau)), au.map(jour -> debut(jour.plusDays(1), fuseau)));
    }

    private static Instant debut(LocalDate jour, ZoneId fuseau) {
        return jour.atStartOfDay(fuseau).toInstant();
    }
}
