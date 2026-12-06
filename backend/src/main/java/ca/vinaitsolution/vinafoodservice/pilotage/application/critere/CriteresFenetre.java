package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Sites lus (ceux de la portée) et période d'une lecture de faits (VF-24). */
public record CriteresFenetre(Set<UUID> sites, Periode periode) {

    public CriteresFenetre {
        sites = Set.copyOf(sites);
        Objects.requireNonNull(periode, "periode");
    }
}
