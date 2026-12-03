package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.PrefactureId;

/** Validation d'une préfacture par l'opératrice (MT-10 c, règle 4). */
public record ValiderPrefactureCommande(PrefactureId prefacture, Acteur acteur) {
}
