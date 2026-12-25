package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PrestatairesSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Affectations datées des prestataires aux sites, publiées par l'organisation (VF-45), lues pour attribuer les faits (VF-98). */
@Component
public class PrestatairesPilotageAdaptateur implements PrestatairesPilotage {

    private final PrestatairesSites prestataires;

    public PrestatairesPilotageAdaptateur(PrestatairesSites prestataires) {
        this.prestataires = prestataires;
    }

    @Override
    @ReferentielBorne
    public List<AffectationPilotageVue> affectations(LocataireId locataire, LocalDate du, LocalDate au) {
        return prestataires.affectations(locataire, du, au).stream()
                .map(affectation -> new AffectationPilotageVue(affectation.siteId(), affectation.prestataireId(), affectation.nom(),
                        affectation.debut(), affectation.fin()))
                .toList();
    }
}
