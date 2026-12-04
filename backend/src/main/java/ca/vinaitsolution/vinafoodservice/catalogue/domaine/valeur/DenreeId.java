package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une denrée du catalogue. */
public record DenreeId(UUID valeur) {

    public DenreeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
