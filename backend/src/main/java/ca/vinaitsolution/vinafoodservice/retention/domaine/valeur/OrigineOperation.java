package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

import java.util.Objects;

/** Nature et auteur d'une opération de conservation consignée (MT-08 c, règle 3) : la tâche planifiée ou une personne. */
public record OrigineOperation(OperationConservation operation, String acteur) {

    public static final String TACHE = "tache-planifiee";

    public OrigineOperation {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(acteur, "acteur");
    }

    public static OrigineOperation tache(OperationConservation operation) {
        return new OrigineOperation(operation, TACHE);
    }
}
