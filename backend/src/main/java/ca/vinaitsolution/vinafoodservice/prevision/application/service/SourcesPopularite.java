package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.CedulesSite;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;

import java.util.Objects;

/** Données lues pour estimer la popularité (VF-17) : services observés, types des mets, présences des contingents, paramètres. */
public record SourcesPopularite(PortionsServies portions, TypesMets types, CedulesSite cedules, ParametresPopulariteRepository parametres,
                                DonneesExclues exclusions) {

    public SourcesPopularite {
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(types, "types");
        Objects.requireNonNull(cedules, "cedules");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(exclusions, "exclusions");
    }
}
