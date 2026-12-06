package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Paramètres validés d'un rapport : périodes calculées selon la périodicité, axe, site facultatif (VF-24). */
public record ParametresRapport(TypeRapport rapport, Periodicite periodicite, Periodes periodes, AxeConsolidation axe,
                                Optional<UUID> site) {

    /** Période A et période B de comparaison (facultative). */
    public record Periodes(Periode a, Optional<Periode> b) {

        public Periodes {
            Objects.requireNonNull(a, "a");
            Objects.requireNonNull(b, "b");
        }
    }

    public ParametresRapport {
        Objects.requireNonNull(rapport, "rapport");
        Objects.requireNonNull(periodicite, "periodicite");
        Objects.requireNonNull(periodes, "periodes");
        Objects.requireNonNull(axe, "axe");
        Objects.requireNonNull(site, "site");
    }

    public Periode a() {
        return periodes.a();
    }

    public Optional<Periode> b() {
        return periodes.b();
    }

    public boolean estUneComparaison() {
        return periodes.b().isPresent();
    }
}
