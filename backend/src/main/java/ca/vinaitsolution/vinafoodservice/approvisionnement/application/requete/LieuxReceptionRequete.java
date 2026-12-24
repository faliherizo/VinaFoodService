package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Lieux de stockage du site d'une commande, offerts au constat (VF-91). */
public record LieuxReceptionRequete(LocataireId locataire, CommandeId commande) {
}
