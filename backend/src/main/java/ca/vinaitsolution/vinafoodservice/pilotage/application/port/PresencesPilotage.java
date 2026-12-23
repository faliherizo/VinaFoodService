package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Présences prévues d'un jour, sommées sur ses repas, par site (couche anticorruption vers la prévision, stratégie du tenant) ; un
 * site sans prévision est absent.
 */
public interface PresencesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; la prévision d'un seul jour, chaque source lue une fois pour tous les sites")
    List<DecompteSitePilotageVue> presences(LocataireId locataire, Set<UUID> sites, LocalDate jour);
}
