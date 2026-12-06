package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Réception d'une commande envoyée (VF-10). */
public record ReceptionId(UUID valeur) {

    public ReceptionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
