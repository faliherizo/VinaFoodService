package ca.vinaitsolution.vinafoodservice.referentiel.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;

public record LireCatalogueRequete(LocataireId locataire, CatalogueId catalogue) {
}
