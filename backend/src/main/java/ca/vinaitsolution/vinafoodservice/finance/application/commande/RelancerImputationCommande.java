package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Relance d'une imputation abandonnée (VF-41) par la personne qui paramètre la finance. */
public record RelancerImputationCommande(LocataireId locataire, UUID imputation) {
}
