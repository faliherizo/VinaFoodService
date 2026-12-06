package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;

/** Un lot de reprise et sa version. */
public record LireLotRequete(LocataireId locataire, LotRepriseId lot) {
}
