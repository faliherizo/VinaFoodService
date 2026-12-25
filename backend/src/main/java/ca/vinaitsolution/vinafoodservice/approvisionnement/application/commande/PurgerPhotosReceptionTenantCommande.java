package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Purge des binaires des photos de non-conformité d'un tenant détruit (VF-91, ADR 0017). */
public record PurgerPhotosReceptionTenantCommande(LocataireId locataire) {
}
