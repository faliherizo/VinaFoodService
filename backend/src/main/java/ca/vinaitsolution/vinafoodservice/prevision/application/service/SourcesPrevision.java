package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;

import java.util.Objects;

/** Données lues pour prévoir les présences (VF-16) ; présences exclues des calculs, écartées de l'historique (VF-39). */
public record SourcesPrevision(CedulesSite cedules, PresenceReelleRepository presences, FacteurRepository facteurs,
                      ParametresPrevisionRepository parametres, DonneesExclues exclusions) {

    public SourcesPrevision {
        Objects.requireNonNull(cedules, "cedules");
        Objects.requireNonNull(presences, "presences");
        Objects.requireNonNull(facteurs, "facteurs");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(exclusions, "exclusions");
    }
}
