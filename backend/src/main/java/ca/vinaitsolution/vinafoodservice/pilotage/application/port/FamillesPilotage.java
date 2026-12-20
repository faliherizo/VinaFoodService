package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.UUID;

/**
 * Libellés des familles d'aliments (catégories de denrées du catalogue désigné par le tenant ; couche anticorruption vers le
 * référentiel, VF-51), valeurs hors vigueur comprises, puisqu'un rapport porte sur le passé ; vide si aucun catalogue n'est désigné.
 */
public interface FamillesPilotage {

    @ReferentielBorne
    Map<UUID, String> libelles(LocataireId locataire, String langue);
}
