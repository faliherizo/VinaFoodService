package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

public record DefinirTableauDeBordCommande(LocataireId locataire, List<String> indicateurs, Acteur auteur) {
}
