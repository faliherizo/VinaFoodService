package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.LireParametresAnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ParametresAnomaliesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;

import java.util.Objects;

/** Paramètres de la détection d'anomalies du tenant (EF-63) ; ceux par défaut, à la version 0, s'il n'en a jamais enregistré. */
public class LireParametresAnomaliesGestionnaire {

    private final ParametresAnomaliesRepository parametres;

    public LireParametresAnomaliesGestionnaire(ParametresAnomaliesRepository parametres) {
        this.parametres = Objects.requireNonNull(parametres, "parametres");
    }

    /** Un réglage par type d'anomalie : la collection est bornée par l'énumération des types. */
    @ReferentielBorne
    public ParametresAnomaliesVue traiter(LireParametresAnomaliesRequete requete) {
        ParametresAnomalies lus = parametres.charger(requete.locataire()).orElseGet(() -> ParametresAnomalies.parDefaut(requete.locataire()));
        return new ParametresAnomaliesVue(lus.reglages(), lus.revision().version().numero());
    }
}
