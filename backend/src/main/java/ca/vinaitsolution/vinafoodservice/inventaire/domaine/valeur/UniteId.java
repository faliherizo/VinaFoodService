package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Unité de mesure (valeur du catalogue désigné par le tenant pour les unités). */
public record UniteId(UUID valeur) {

    public UniteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
