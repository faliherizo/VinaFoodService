package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Unité de mesure : valeur du catalogue des unités du tenant (ADR 0103). */
public record UniteId(UUID valeur) {

    public UniteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
