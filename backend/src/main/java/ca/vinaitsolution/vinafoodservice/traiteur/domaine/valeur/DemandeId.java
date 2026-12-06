package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Demande de service de traiteur. */
public record DemandeId(UUID valeur) {

    public DemandeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
