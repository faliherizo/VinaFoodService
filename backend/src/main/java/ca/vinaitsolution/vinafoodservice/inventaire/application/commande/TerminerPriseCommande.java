package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;

/** Termine une prise : ses écarts deviennent des ajustements du journal (EF-32, EF-33). */
public record TerminerPriseCommande(LocataireId locataire, PriseId prise, Acteur auteur) {
}
