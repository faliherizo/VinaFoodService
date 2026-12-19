package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Pièce jointe d'une demande de crédit ou de charge (VF-41). */
public record PieceJointeId(UUID valeur) {

    public PieceJointeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
