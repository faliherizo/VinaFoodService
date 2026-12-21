package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;

/**
 * Date d'ouverture de l'inventaire repris d'un site (VF-64, EF-59) : le stock repris est celui du début de ce jour, au fuseau du
 * site, puisque c'est là que l'inventaire borne ses jours. Le moment retenu ne dépasse jamais l'instant présent : à l'ouest du
 * fuseau de l'application, le jour courant peut n'avoir pas encore commencé au site.
 */
public record DateOuverture(LocalDate jour, Instant maintenant) {

    public static final String CHAMP = "dateOuverture";
    public static final String FUTURE = "inventaire.reprise.date-ouverture.future";
    public static final String PERIODE_CLOSE = "inventaire.reprise.date-ouverture.periode-close";
    public static final String POSTERIEURE = "inventaire.reprise.date-ouverture.posterieure";

    public DateOuverture {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(maintenant, "maintenant");
    }

    /**
     * Date saisie, ou aujourd'hui sans saisie.
     *
     * @throws ValidationEchouee sur {@code dateOuverture} si elle est future
     */
    public static DateOuverture saisie(Optional<LocalDate> jour, LocalDate aujourdhui, Instant maintenant) {
        if (jour.filter(saisi -> saisi.isAfter(aujourdhui)).isPresent()) {
            throw ValidationEchouee.surLeChamp(CHAMP, FUTURE);
        }
        return new DateOuverture(jour.orElse(aujourdhui), maintenant);
    }

    /** Instant où le stock repris entre au journal du site. */
    public Instant moment(ZoneId fuseauDuSite) {
        Instant debut = jour.atStartOfDay(fuseauDuSite).toInstant();
        return debut.isAfter(maintenant) ? maintenant : debut;
    }

    /** L'ouverture vient-elle un autre jour, après ce mouvement du site ? Le même jour, elle le précède : elle est admise. */
    public boolean suit(Instant mouvement, ZoneId fuseauDuSite) {
        return mouvement.atZone(fuseauDuSite).toLocalDate().isBefore(moment(fuseauDuSite).atZone(fuseauDuSite).toLocalDate());
    }
}
