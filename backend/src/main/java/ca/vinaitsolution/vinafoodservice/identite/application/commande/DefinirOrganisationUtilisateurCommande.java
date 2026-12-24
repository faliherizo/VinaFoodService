package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

/** Rattacher l'utilisateur au donneur d'ordre ou à une organisation partenaire, à partir du jour de l'horloge (ADR 0201). */
public record DefinirOrganisationUtilisateurCommande(LocataireId locataire, UtilisateurId utilisateur, CibleAppartenance cible) {
}
