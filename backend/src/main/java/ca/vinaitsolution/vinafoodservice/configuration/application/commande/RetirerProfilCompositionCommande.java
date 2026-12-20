package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;

public record RetirerProfilCompositionCommande(LocataireId locataire, ProfilCompositionId profil, Acteur auteur) {
}
