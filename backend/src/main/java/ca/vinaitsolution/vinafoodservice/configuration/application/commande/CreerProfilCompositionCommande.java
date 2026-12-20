package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record CreerProfilCompositionCommande(LocataireId locataire, ContenuProfilCommande contenu, Acteur auteur) {
}
