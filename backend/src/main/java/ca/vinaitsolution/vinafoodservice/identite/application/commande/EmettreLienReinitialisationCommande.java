package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;

import java.time.Duration;

/** Émission d'un lien de (ré)initialisation pour ce compte, valable pour la durée du tenant. */
public record EmettreLienReinitialisationCommande(CodeOrganisation organisation, CompteLocal compte, Duration validite) {
}
