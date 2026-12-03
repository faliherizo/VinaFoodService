package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** État d'activation d'un type et justification enregistrée lors de la dernière activation. */
public record Activation(boolean estActif, Optional<Justification> justification) {

    public Activation {
        Objects.requireNonNull(justification, "justification");
    }

    public static Activation inactive() {
        return new Activation(false, Optional.empty());
    }
}
