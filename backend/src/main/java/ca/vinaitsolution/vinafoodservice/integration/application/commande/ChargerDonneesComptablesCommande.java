package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Chargement à la demande d'une donnée comptable (VF-27) : {@code BUDGETS}, {@code FACTURES} ou {@code PAIEMENTS}. */
public record ChargerDonneesComptablesCommande(LocataireId locataire, Optional<String> type) {
}
