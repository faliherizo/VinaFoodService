package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CompositionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;

import java.util.Objects;

/** Lectures du tableau de bord (ADR 0141) : sites du tenant et composition retenue par le tenant. */
public record LecturesTableau(SitesPilotage sites, CompositionPilotage composition) {

    public LecturesTableau {
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(composition, "composition");
    }
}
