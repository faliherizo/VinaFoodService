package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Binaire d'une pièce jointe d'une demande de la portée de lecture (VF-41). */
public record LirePieceJointeRequete(LocataireId locataire, UUID demande, UUID piece) {
}
