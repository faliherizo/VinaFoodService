package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une liste de prix chargée. */
public record ListePrixId(UUID valeur) {

    public ListePrixId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
