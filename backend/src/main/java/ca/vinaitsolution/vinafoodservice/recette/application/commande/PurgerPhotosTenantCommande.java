package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Retrait de tous les binaires des photographies d'un tenant détruit (ADR 0017, ADR 0117). */
public record PurgerPhotosTenantCommande(LocataireId locataire) {
}
