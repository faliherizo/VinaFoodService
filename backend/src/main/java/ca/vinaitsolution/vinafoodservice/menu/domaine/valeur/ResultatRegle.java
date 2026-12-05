package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Résultat d'une règle sur un cycle : conforme sans violation ; bloquant si la règle l'est et qu'elle est violée. */
public record ResultatRegle(RegleAppliquee regle, List<Violation> violations) {

    public ResultatRegle {
        Objects.requireNonNull(regle, "regle");
        violations = List.copyOf(violations);
    }

    public boolean estConforme() {
        return violations.isEmpty();
    }

    public boolean estBloquant() {
        return !estConforme() && regle.severite() == Severite.BLOQUANTE;
    }
}
