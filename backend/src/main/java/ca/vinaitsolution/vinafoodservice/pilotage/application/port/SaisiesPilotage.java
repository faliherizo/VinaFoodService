package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;

import java.util.List;

/**
 * Saisies tracées d'un site, de la plus ancienne à la plus récente (couche anticorruption vers le journal des saisies de l'audit).
 *
 * <p>Au-delà de 5 000 saisies, la lecture échoue (jamais tronquée) : le détecteur est alors annoncé indisponible.
 */
public interface SaisiesPilotage {

    @LectureComposeeBornee(borne = "≤ 5 000 saisies d'un site")
    List<SaisiePilotageVue> saisies(LocataireId locataire, CriteresSaisiesPilotage criteres);
}
