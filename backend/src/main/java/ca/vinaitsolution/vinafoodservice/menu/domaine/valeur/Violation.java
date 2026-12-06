package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Violation d'une règle, située (repas du cycle) et expliquée : les mets en cause et les facteurs (ADR 0104). */
public record Violation(RepasDuCycle repas, List<RecetteId> mets, List<Facteur> facteurs) {

    public Violation {
        Objects.requireNonNull(repas, "repas");
        mets = List.copyOf(mets);
        facteurs = List.copyOf(facteurs);
    }
}
