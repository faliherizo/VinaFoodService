package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Commande d'approvisionnement. */
public record CommandeId(UUID valeur) {

    public CommandeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
