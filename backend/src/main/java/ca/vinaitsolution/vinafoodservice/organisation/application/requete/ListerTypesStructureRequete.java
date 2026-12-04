package ca.vinaitsolution.vinafoodservice.organisation.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

public record ListerTypesStructureRequete(LocataireId locataire, UsageCatalogue usage) {
}
