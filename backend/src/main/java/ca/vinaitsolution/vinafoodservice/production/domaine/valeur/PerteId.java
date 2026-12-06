package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une écriture du registre des pertes (VF-13, EF-46). */
public record PerteId(UUID valeur) {

    public PerteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
