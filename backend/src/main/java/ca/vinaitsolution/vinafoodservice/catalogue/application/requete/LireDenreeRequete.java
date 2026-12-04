package ca.vinaitsolution.vinafoodservice.catalogue.application.requete;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record LireDenreeRequete(LocataireId locataire, DenreeId denree) {
}
