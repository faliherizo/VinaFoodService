package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CompositionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;

import java.util.Objects;

/**
 * Lectures du tableau de bord (ADR 0141) : sites du tenant, composition retenue par le tenant et transaction unique de la lecture
 * composée (VF-34b, ADR 0163).
 */
public record LecturesTableau(SitesPilotage sites, CompositionPilotage composition, LectureUniquePilotage lecture) {

    public LecturesTableau {
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(composition, "composition");
        Objects.requireNonNull(lecture, "lecture");
    }
}
