package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/**
 * Chargement à la demande d'une donnée comptable (VF-27) : {@code BUDGETS}, {@code FACTURES} ou {@code PAIEMENTS} ; complet, toutes les
 * lignes de l'échange sont relues, sans « depuis » (reprise de la quarantaine, VF-41).
 */
public record ChargerDonneesComptablesCommande(LocataireId locataire, Optional<String> type, boolean complet) {

    /** Lignes modifiées depuis le dernier chargement réussi. */
    public ChargerDonneesComptablesCommande(LocataireId locataire, Optional<String> type) {
        this(locataire, type, false);
    }
}
