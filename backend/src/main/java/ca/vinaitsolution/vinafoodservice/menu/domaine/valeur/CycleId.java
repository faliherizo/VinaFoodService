package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un cycle de menus. */
public record CycleId(UUID valeur) {

    public CycleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
