package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Lieu de stockage d'un site (module organisation), choisi au constat pour ranger le lot reçu (VF-91, ADR 0132). */
public record LieuStockageId(UUID valeur) {

    public LieuStockageId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
