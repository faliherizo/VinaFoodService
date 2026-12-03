package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/** L'administrateur des accès ouvre (ou rouvre) le compte local d'un utilisateur : un lien de définition part à cette adresse. */
public record OuvrirCompteLocalCommande(LocataireId locataire, UtilisateurId utilisateur, CourrielCompte courriel) {
}
