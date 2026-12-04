package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un contrat d'approvisionnement. */
public record ContratId(UUID valeur) {

    public ContratId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
