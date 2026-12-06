package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;

/** Une ligne d'une prise : celle d'une denrée, relue après son compte. */
public record LignePriseRequete(LocataireId locataire, PriseId prise, DenreeId denree) {
}
