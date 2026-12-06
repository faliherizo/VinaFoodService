package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;

/** Une demande de crédit ou de charge en détail. */
public record LireDemandeRequete(LocataireId locataire, DemandeId demande) {
}
