package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;

/** Compte d'une denrée à une prise en cours ; {@code confirme} accepte un écart hors seuil (EF-63). */
public record CompterCommande(LocataireId locataire, PriseId prise, Saisie saisie, Acteur auteur) {

    /** Denrée, quantité comptée dans l'unité choisie, confirmation d'un écart hors seuil. */
    public record Saisie(DenreeId denree, QuantiteSaisie quantite, boolean confirme) {
    }
}
