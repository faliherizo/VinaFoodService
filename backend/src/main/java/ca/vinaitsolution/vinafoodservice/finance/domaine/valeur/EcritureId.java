package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Écriture du journal financier (VF-22) : pièce immuable, jamais modifiée ni supprimée. */
public record EcritureId(UUID valeur) {

    public EcritureId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
