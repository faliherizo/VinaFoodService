package ca.vinaitsolution.vinafoodservice.incident.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.incident.application.requete.LireSeuilsRequete;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.SeuilsVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;

import java.util.Optional;

/** Seuils appliqués au tenant : les siens, ou ceux de la plateforme (ST-12 a, règle 1). */
public class LireSeuilsGestionnaire {

    private final SeuilsDetectionRepository seuils;
    private final SeuilsDetection parDefaut;

    public LireSeuilsGestionnaire(SeuilsDetectionRepository seuils, SeuilsDetection parDefaut) {
        this.seuils = seuils;
        this.parDefaut = parDefaut;
    }

    public Optional<SeuilsVue> traiter(LireSeuilsRequete requete) {
        Optional<SeuilsDetection> propres = seuils.charger(requete.locataire());
        SeuilsDetection appliques = propres.orElse(parDefaut);
        return Optional.of(new SeuilsVue(appliques.seuil(), appliques.fenetre().toMinutes(), propres.isEmpty()));
    }
}
