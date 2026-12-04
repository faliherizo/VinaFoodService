package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Création d'un compte par le répertoire du client (SCIM {@code POST /Users}, ENF-08). Journalisée sous l'acteur SCIM. */
public record ProvisionnerUtilisateurCommande(LocataireId locataire, String nomUtilisateur, String nomAffiche, String identifiantExterne,
                                              boolean actif, Acteur auteur) {
}
