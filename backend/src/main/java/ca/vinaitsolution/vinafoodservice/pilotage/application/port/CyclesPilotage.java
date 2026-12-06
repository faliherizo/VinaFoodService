package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Cycles de menus soumis à la validation, par site (couche anticorruption vers le menu) ; un site sans cycle soumis est absent. */
public interface CyclesPilotage {

    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    List<DecompteSitePilotageVue> enValidation(LocataireId locataire, Set<UUID> sites);
}
