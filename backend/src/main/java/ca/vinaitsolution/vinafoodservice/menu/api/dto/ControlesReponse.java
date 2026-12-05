package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Contrôle d'un cycle à la date des prix : chaque règle active, son statut et ses violations expliquées par leurs facteurs. */
public record ControlesReponse(LocalDate date, boolean estBloquant, List<Regle> regles) {

    /** Résultat d'une règle : {@code CONFORME} ou {@code NON_CONFORME}. */
    public record Regle(UUID regleId, String strategie, String severite, String statut, List<Violation> violations) {
    }

    /** Repas en défaut, mets en cause et facteurs publiés par la stratégie (ADR 0104). */
    public record Violation(int jour, UUID typeRepasId, List<UUID> mets, List<FacteurViolation> facteurs) {
    }

    /** Facteur d'une violation. */
    public record FacteurViolation(String code, String valeur) {
    }
}
