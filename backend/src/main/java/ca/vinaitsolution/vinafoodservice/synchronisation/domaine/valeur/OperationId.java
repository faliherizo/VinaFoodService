package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une saisie de la tablette, généré par le client : clé d'idempotence de son rejeu (ADR 0102). */
public record OperationId(UUID valeur) {

    public OperationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
