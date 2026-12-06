package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Demande de crédit ou de charge adressée à un fournisseur. */
public record DemandeId(UUID valeur) {

    public DemandeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
