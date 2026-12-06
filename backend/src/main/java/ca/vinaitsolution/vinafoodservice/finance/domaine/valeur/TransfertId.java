package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un transfert intersites (VF-23). */
public record TransfertId(UUID valeur) {

    public TransfertId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
