package ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireSeuilsRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.SeuilsVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;

import java.util.Optional;

/** Règles de détection appliquées au tenant : les siennes, ou celles de la plateforme à la version 0 (ADR 0196). */
public class LireSeuilsGestionnaire {

    private final ParametresDetectionRepository parametres;
    private final ParametresDetection.Reglages parDefaut;

    public LireSeuilsGestionnaire(ParametresDetectionRepository parametres, ParametresDetection.Reglages parDefaut) {
        this.parametres = parametres;
        this.parDefaut = parDefaut;
    }

    public Optional<SeuilsVue> traiter(LireSeuilsRequete requete) {
        Optional<ParametresDetection> propres = parametres.charger(requete.locataire());
        ParametresDetection appliques = propres.orElseGet(() -> ParametresDetection.parDefaut(requete.locataire(), parDefaut));
        return Optional.of(SeuilsVue.de(appliques.reglages(), appliques.revision().version().numero(), propres.isEmpty()));
    }
}
