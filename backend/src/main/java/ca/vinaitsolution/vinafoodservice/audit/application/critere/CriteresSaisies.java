package ca.vinaitsolution.vinafoodservice.audit.application.critere;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Filtres du journal des saisies (EF-62) : nature, site, objet, période (jours du fuseau de l'horloge, bornes incluses) ; et la portée
 * du lecteur — vide : tout le tenant, saisies sans site comprises ; sinon, les saisies de ces seuls sites.
 */
public record CriteresSaisies(Optional<String> nature, Optional<UUID> site, Optional<String> objet, Optional<LocalDate> debut,
                              Optional<LocalDate> fin, Optional<Set<UUID>> portee) {

    public CriteresSaisies {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        portee = Objects.requireNonNull(portee, "portee").map(Set::copyOf);
    }

    /** Mêmes filtres, limités à la portée du lecteur. */
    public CriteresSaisies limitesA(Optional<Set<UUID>> sites) {
        return new CriteresSaisies(nature, site, objet, debut, fin, sites);
    }
}
