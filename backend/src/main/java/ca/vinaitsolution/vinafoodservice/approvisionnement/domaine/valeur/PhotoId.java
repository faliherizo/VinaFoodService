package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une photo de non-conformité (VF-91). */
public record PhotoId(UUID valeur) {

    public PhotoId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
