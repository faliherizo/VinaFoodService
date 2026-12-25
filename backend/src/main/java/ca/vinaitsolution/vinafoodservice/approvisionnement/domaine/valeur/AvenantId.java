package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Avenant au bon d'une commande envoyée (VF-92). */
public record AvenantId(UUID valeur) {

    public AvenantId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
