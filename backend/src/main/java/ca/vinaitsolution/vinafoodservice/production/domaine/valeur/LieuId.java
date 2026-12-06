package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Lieu de stockage d'un site (référence logique vers le module organisation). */
public record LieuId(UUID valeur) {

    public LieuId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
