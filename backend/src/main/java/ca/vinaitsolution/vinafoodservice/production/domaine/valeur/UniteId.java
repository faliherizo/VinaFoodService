package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Unité de mesure d'une denrée, valeur du catalogue des unités du tenant (ADR 0103). */
public record UniteId(UUID valeur) {

    public UniteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
