package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;

/**
 * Denrées actives dont le nom ou le code contient un texte (couche anticorruption vers le catalogue, VF-91) : nom et unité principale,
 * au plus {@value #PROPOSITIONS_MAX}.
 */
public interface DenreesSubstituables {

    int PROPOSITIONS_MAX = 20;

    Map<DenreeId, ConversionsDenree> rechercher(LocataireId locataire, String texte);
}
