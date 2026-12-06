package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Détail d'un budget. */
public record LireBudgetRequete(LocataireId locataire, UUID budget) {
}
