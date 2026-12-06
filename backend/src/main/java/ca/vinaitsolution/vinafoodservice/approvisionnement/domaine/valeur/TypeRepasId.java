package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de repas : valeur du catalogue désigné par le tenant (ADR 0005). */
public record TypeRepasId(UUID valeur) {

    public TypeRepasId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
