package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Valeur du référentiel des durées de conservation du tenant (ADR 0005). */
public record DureeId(UUID valeur) {

    public DureeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
