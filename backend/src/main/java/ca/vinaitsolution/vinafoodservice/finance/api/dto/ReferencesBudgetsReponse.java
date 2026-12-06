package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Repères de l'écran des budgets : calendrier, portée, sites, prestataires, fréquences, seuils, dernière écriture (nulle si aucune) et
 * fraîcheur des données comptables (VF-27).
 */
public record ReferencesBudgetsReponse(int exerciceCourant, LocalDate aujourdhui, String semaineCourante, boolean porteeLimitee,
                                       List<SiteBudgetReponse> sites, List<PrestataireBudgetReponse> prestataires, List<String> frequences,
                                       ParametresBudgetReponse parametres, LocalDate derniereEcriture,
                                       DonneesComptablesBudgetsReponse donneesComptables) {

    /** Connecteur financier actif, fin du dernier chargement réussi et du dernier échoué (nulles si aucun), retard. */
    public record DonneesComptablesBudgetsReponse(boolean connecteurActif, Instant dernierChargement, Instant dernierEchec,
                                                  boolean enRetard) {
    }
}
