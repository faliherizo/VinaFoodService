package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Plage réseau interne de l'établissement (EF-33) : saisie en CIDR, avec un libellé. Journalisée (MT-05). */
public record AjouterPlageCommande(LocataireId locataire, String plage, String libelle) {
}
