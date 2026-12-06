package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;

/** Une prise d'inventaire. */
public record LirePriseRequete(LocataireId locataire, PriseId prise) {
}
