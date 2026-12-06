package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un scénario de simulation enregistré (VF-20). */
public record ScenarioId(UUID valeur) {

    public ScenarioId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
