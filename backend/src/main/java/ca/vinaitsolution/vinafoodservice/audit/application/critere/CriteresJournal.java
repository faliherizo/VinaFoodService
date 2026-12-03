package ca.vinaitsolution.vinafoodservice.audit.application.critere;

import java.time.LocalDate;
import java.util.Optional;

/** Filtres du journal (MT-05, règle 4) : famille (« module.famille » ou « module »), objet, acteur, période de jours inclusifs. */
public record CriteresJournal(Optional<String> famille, Optional<String> objet, Optional<String> acteur, Optional<LocalDate> debut,
                              Optional<LocalDate> fin) {

    public static final CriteresJournal AUCUN = new CriteresJournal(Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty());
}
