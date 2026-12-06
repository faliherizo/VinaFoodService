package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.configuration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.CompositionTableauPubliee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CompositionPilotage;
import org.springframework.stereotype.Component;

import java.util.List;

/** Indicateurs retenus par le tenant, publiés par la configuration (composition du tableau de bord du socle). */
@Component
public class CompositionPilotageAdaptateur implements CompositionPilotage {

    private final CompositionTableauPubliee composition;

    public CompositionPilotageAdaptateur(CompositionTableauPubliee composition) {
        this.composition = composition;
    }

    @Override
    @ReferentielBorne
    public List<String> retenus(LocataireId locataire) {
        return composition.retenus(locataire);
    }
}
