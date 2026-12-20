package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.configuration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.CompositionTableauPubliee;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.CompositionTableauPublieeVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CompositionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CompositionPilotageVue;
import org.springframework.stereotype.Component;

/** Composition du tableau de bord de la personne, publiée par la configuration (profil de ses rôles, VF-52). */
@Component
public class CompositionPilotageAdaptateur implements CompositionPilotage {

    private final CompositionTableauPubliee composition;

    public CompositionPilotageAdaptateur(CompositionTableauPubliee composition) {
        this.composition = composition;
    }

    @Override
    public CompositionPilotageVue composition(LocataireId locataire, Acteur acteur) {
        CompositionTableauPublieeVue publiee = composition.composition(locataire, acteur);
        return new CompositionPilotageVue(publiee.profil(), publiee.indicateurs());
    }
}
