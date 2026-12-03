package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

/** « Mot de passe oublié » (DV-4.7) : la personne désigne son organisation et son identifiant. */
public record DemanderReinitialisationCommande(CodeOrganisation organisation, SujetUtilisateur identifiant) {
}
