package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Contenu d'une photo de non-conformité d'une réception de la commande (VF-91). */
public record LirePhotoConstatRequete(LocataireId locataire, CommandeId commande, PhotoId photo) {
}
