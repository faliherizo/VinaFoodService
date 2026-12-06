package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Mouvement du journal de l'inventaire. */
public record MouvementId(UUID valeur) {

    public MouvementId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
