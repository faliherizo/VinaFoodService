package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Inscription au registre de congélation (EF-44). */
public record CongelationId(UUID valeur) {

    public CongelationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
