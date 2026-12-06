package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Lieu de stockage d'un site (module organisation, référence logique). */
public record LieuId(UUID valeur) {

    public LieuId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
