package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Saisie reçue de la tablette et inscrite au journal d'idempotence : clé, type, auteur, instant de la saisie, instant de réception. */
public record OperationRecue(OperationId id, TypeOperation type, Acteur auteur, Instant saisieLe, Instant recueLe) {

    public OperationRecue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(saisieLe, "saisieLe");
        Objects.requireNonNull(recueLe, "recueLe");
    }
}
