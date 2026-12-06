package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.UnitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;

import java.util.Objects;

/** Lectures du calcul des alertes : sites du tenant, paramètres des alertes, codes des unités, accusés. */
public record LecturesAlertes(SitesPilotage sites, ParametresAlertesRepository parametres, UnitesPilotage unites,
                              AccusesAlertesLecture accuses) {

    public LecturesAlertes {
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(unites, "unites");
        Objects.requireNonNull(accuses, "accuses");
    }
}
