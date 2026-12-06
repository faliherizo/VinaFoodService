package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une décision enregistrée sur une recommandation. */
public record DecisionRecommandationId(UUID valeur) {

    public DecisionRecommandationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
