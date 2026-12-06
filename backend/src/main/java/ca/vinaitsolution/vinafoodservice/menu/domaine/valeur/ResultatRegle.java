package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.List;
import java.util.Objects;

/**
 * Résultat d'une règle sur un cycle (ADR 0104) : son statut, ses violations et les facteurs qui valent pour toute la règle (ex. mets
 * non classés par l'équilibre de coût, même sans violation). Bloquant si la règle est bloquante et qu'elle n'est pas conforme —
 * violée, ou non évaluée faute de stratégie offerte. Construit par {@link #evaluee} ou {@link #indisponible}.
 */
public record ResultatRegle(RegleAppliquee regle, StatutRegle statut, List<Violation> violations, List<Facteur> facteurs) {

    public ResultatRegle {
        Objects.requireNonNull(regle, "regle");
        Objects.requireNonNull(statut, "statut");
        violations = List.copyOf(violations);
        facteurs = List.copyOf(facteurs);
    }

    /** Règle évaluée par sa stratégie : conforme sans violation. */
    public static ResultatRegle evaluee(RegleAppliquee regle, List<Violation> violations, List<Facteur> facteurs) {
        return new ResultatRegle(regle, violations.isEmpty() ? StatutRegle.CONFORME : StatutRegle.NON_CONFORME, violations, facteurs);
    }

    /** Règle dont la stratégie n'est plus offerte par le logiciel : non évaluée, et dite telle. */
    public static ResultatRegle indisponible(RegleAppliquee regle) {
        return new ResultatRegle(regle, StatutRegle.STRATEGIE_INDISPONIBLE, List.of(), List.of());
    }

    public boolean estConforme() {
        return statut == StatutRegle.CONFORME;
    }

    public boolean estBloquant() {
        return !estConforme() && regle.severite() == Severite.BLOQUANTE;
    }
}
