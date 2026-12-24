package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Articles du fournisseur d'une commande dont la denrée correspond au texte recherché, à substituer au constat (VF-91). */
public record ListerSubstitutsRequete(LocataireId locataire, CommandeId commande, String recherche) {
}
