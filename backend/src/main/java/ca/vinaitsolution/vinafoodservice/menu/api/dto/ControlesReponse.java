package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Contrôle d'un cycle à la date des prix : chaque règle appliquée, son statut et ses violations expliquées par leurs facteurs. Les
 * règles sont celles figées à l'approbation du cycle ({@code reglesFigeesLe}, VF-90), sinon les règles actives qui visent son site
 * ({@code reglesFigeesLe} nul).
 */
public record ControlesReponse(LocalDate date, boolean estBloquant, List<Regle> regles, Instant reglesFigeesLe) {

    /**
     * Résultat d'une règle : {@code CONFORME}, {@code NON_CONFORME} ou {@code STRATEGIE_INDISPONIBLE} (stratégie que le logiciel
     * n'offre plus : règle non évaluée) ; ses violations et les facteurs qui valent pour toute la règle (ex. {@code nonClasses}).
     */
    public record Regle(UUID regleId, String strategie, String severite, String statut, List<Violation> violations,
                        List<FacteurViolation> facteurs) {
    }

    /** Repas en défaut, mets en cause et facteurs publiés par la stratégie (ADR 0104). */
    public record Violation(int jour, UUID typeRepasId, List<UUID> mets, List<FacteurViolation> facteurs) {
    }

    /** Facteur d'une violation ou d'une règle. */
    public record FacteurViolation(String code, String valeur) {
    }
}
