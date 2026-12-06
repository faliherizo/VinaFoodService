package ca.vinaitsolution.vinafoodservice.traiteur.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

/** Détail d'une demande, pour son examen. */
public record DemandeRequete(LocataireId locataire, DemandeId demande) {
}
