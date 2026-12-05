package ca.vinaitsolution.vinafoodservice.cout.application.service;

import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DenreesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.FournisseursSite;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;

import java.util.Objects;

/** Ports des modules lus par le coût de revient : fournisseurs du site, recettes actives, denrées, offres. */
public record SourcesCout(FournisseursSite fournisseurs, CompositionsCout compositions, DenreesCout denrees, OffresSite offres) {

    public SourcesCout {
        Objects.requireNonNull(fournisseurs, "fournisseurs");
        Objects.requireNonNull(compositions, "compositions");
        Objects.requireNonNull(denrees, "denrees");
        Objects.requireNonNull(offres, "offres");
    }
}
