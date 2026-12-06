package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PrestatairesSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrestatairePilotageVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Prestataires des sites au jour, publiés par l'organisation. */
@Component
public class PrestatairesPilotageAdaptateur implements PrestatairesPilotage {

    private final PrestatairesSites prestataires;

    public PrestatairesPilotageAdaptateur(PrestatairesSites prestataires) {
        this.prestataires = prestataires;
    }

    @Override
    @ReferentielBorne
    public List<PrestatairePilotageVue> prestataires(LocataireId locataire, LocalDate jour) {
        return prestataires.prestataires(locataire, jour).stream()
                .map(prestataire -> new PrestatairePilotageVue(prestataire.siteId(), prestataire.prestataireId(), prestataire.nom()))
                .toList();
    }
}
