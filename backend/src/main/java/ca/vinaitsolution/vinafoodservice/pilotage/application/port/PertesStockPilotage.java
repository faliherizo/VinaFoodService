package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteStockPilotageVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pertes supérieures au stock de plusieurs sites, survenues de l'instant {@code depuis} à {@code jusqua}, lues en une fois et rendues
 * par site (couche anticorruption vers l'inventaire, VF-39) ; au-delà de la borne de l'inventaire, la lecture échoue.
 */
public interface PertesStockPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 20 000 pertes")
    Map<UUID, List<PerteStockPilotageVue>> pertes(LocataireId locataire, CriteresSaisiesPilotage criteres);
}
