package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Saisies tracées de plusieurs sites, lues en une fois et rendues par site, chacune de la plus ancienne à la plus récente (couche
 * anticorruption vers le journal des saisies de l'audit, VF-34b) ; un site sans saisie est absent.
 *
 * <p>Au-delà de 5 000 saisies d'un site, la lecture échoue (jamais tronquée) : le détecteur est alors annoncé indisponible.
 */
public interface SaisiesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 5 000 saisies")
    Map<UUID, List<SaisiePilotageVue>> saisies(LocataireId locataire, CriteresSaisiesPilotage criteres);
}
