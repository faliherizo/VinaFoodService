package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.Set;

/** Denrées vues de l'approvisionnement (couche anticorruption vers le catalogue) : nom, unité principale, conversions. */
public interface DenreesApprovisionnement {

    Map<DenreeId, ConversionsDenree> denrees(LocataireId locataire, Set<DenreeId> denrees);
}
