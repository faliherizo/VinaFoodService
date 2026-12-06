package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LireParametresControleRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ProjectionControle;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;

import java.util.Optional;

/** Paramètres du contrôle des prix facturés : ceux du tenant, ou, jamais enregistrés, aucune tolérance ni seuil, en version 0. */
public class LireParametresControleGestionnaire {

    private final ControlePrixLecture lecture;

    public LireParametresControleGestionnaire(ControlePrixLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<ParametresControleVue> traiter(LireParametresControleRequete requete) {
        return Optional.of(lecture.parametres(requete.locataire()).orElse(ProjectionControle.PAR_DEFAUT));
    }
}
