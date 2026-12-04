package ca.vinaitsolution.vinafoodservice.organisation.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

/** Un site du tenant et sa version courante, avant sa modification (VF-01d). */
public record LireInstallationRequete(LocataireId locataire, InstallationId installation) {
}
