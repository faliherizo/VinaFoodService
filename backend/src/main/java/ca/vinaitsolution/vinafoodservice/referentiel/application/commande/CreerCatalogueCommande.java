package ca.vinaitsolution.vinafoodservice.referentiel.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;

public record CreerCatalogueCommande(LocataireId locataire, String code, Map<String, String> libelles, Acteur auteur) {
}
