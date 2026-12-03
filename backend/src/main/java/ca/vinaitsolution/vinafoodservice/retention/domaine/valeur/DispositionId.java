package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une demande de disposition (MT-08 c). */
public record DispositionId(UUID valeur) {

    public DispositionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
