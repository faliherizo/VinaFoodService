package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record LieuStockageId(UUID valeur) {

    public LieuStockageId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
