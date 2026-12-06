package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Lot d'une denrée au site (EF-34). */
public record LotId(UUID valeur) {

    public LotId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
