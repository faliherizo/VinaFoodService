package ca.vinaitsolution.vinafoodservice.inventaire.application.critere;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Filtres des lots d'un site : une denrée ; une péremption au plus tard ce jour (lots qui approchent de leur échéance). */
public record CriteresLots(Optional<DenreeId> denree, Optional<LocalDate> peremptionAuPlusTard) {

    public CriteresLots {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(peremptionAuPlusTard, "peremptionAuPlusTard");
    }
}
