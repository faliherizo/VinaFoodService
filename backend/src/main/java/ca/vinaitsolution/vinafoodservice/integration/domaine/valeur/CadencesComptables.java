package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;

/**
 * Cadences des chargements planifiés, choisies par le tenant (ADR 0005) : budgets (quotidien attendu, I7) et factures et paiements
 * (hebdomadaire attendu, I8), de 1 à 168 heures, ou 0 pour un chargement à la demande seulement.
 */
public record CadencesComptables(FrequenceTirage budgets, FrequenceTirage factures) {

    public CadencesComptables {
        Objects.requireNonNull(budgets, "budgets");
        Objects.requireNonNull(factures, "factures");
    }

    public FrequenceTirage de(TypeChargement type) {
        return type == TypeChargement.BUDGETS ? budgets : factures;
    }
}
