package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.UUID;

/** Code de chaque unité du catalogue des unités désigné par le tenant (couche anticorruption vers les référentiels). */
public interface UnitesPilotage {

    @ReferentielBorne
    Map<UUID, String> codes(LocataireId locataire);
}
