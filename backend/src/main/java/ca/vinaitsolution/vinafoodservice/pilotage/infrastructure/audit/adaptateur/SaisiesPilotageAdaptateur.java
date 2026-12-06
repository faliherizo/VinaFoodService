package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.audit.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import org.springframework.stereotype.Component;

import java.util.List;

/** Saisies tracées d'un site, lues par le port publié du journal des saisies (VF-31, EF-62). */
@Component
public class SaisiesPilotageAdaptateur implements SaisiesPilotage {

    private final SaisiesPubliees saisies;

    public SaisiesPilotageAdaptateur(SaisiesPubliees saisies) {
        this.saisies = saisies;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 5 000 saisies d'un site")
    public List<SaisiePilotageVue> saisies(LocataireId locataire, CriteresSaisiesPilotage criteres) {
        return saisies.saisies(locataire, new SaisiesPubliees.Fenetre(criteres.site().toString(), criteres.depuis(), criteres.jusqua()))
                .stream().map(saisie -> new SaisiePilotageVue(saisie.nature(), saisie.objet(), saisie.jour(), saisie.valeur(),
                        saisie.auteur(), saisie.le())).toList();
    }
}
