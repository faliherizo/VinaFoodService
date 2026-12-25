package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

/** Nouvelle version d'un cycle approuvé, qui en reprend la composition en brouillon (VF-90, ADR 0205). */
public record CreerNouvelleVersionCommande(LocataireId locataire, CycleId cycle, Acteur auteur) {
}
