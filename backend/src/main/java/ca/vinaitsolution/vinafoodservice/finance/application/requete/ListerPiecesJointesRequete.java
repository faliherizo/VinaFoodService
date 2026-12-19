package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Pièces jointes d'une demande de la portée de lecture (VF-41). */
public record ListerPiecesJointesRequete(LocataireId locataire, UUID demande) {
}
