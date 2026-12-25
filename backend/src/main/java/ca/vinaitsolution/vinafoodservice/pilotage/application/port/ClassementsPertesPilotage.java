package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.UUID;

/**
 * Libellés des causes et des catégories de pertes (EF-50, VF-98) dans la langue demandée, sinon en fr-CA, sinon le code : valeurs,
 * retirées comprises, des catalogues que le tenant a désignés pour la production (rôles publiés par la production) ; vide si aucun
 * n'est désigné (couche anticorruption vers le référentiel).
 */
public interface ClassementsPertesPilotage {

    @ReferentielBorne
    Map<UUID, String> causes(LocataireId locataire, String langue);

    @ReferentielBorne
    Map<UUID, String> categories(LocataireId locataire, String langue);
}
