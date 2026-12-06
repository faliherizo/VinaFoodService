package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.UUID;

/**
 * Libellés des types de repas (les « menus » consolidés, EF-14) dans la langue demandée, sinon en fr-CA : valeurs du catalogue que le
 * tenant a désigné pour la production ; vide si aucun n'est désigné (couche anticorruption vers le référentiel).
 */
public interface TypesRepasPilotage {

    @ReferentielBorne
    Map<UUID, String> libelles(LocataireId locataire, String langue);
}
