package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;

import java.util.Objects;
import java.util.Optional;

/**
 * Indicateur d'un tableau de bord (EF-60, ADR 0141) : sa période (et la période comparée), le nombre de sites comptés, sa mesure,
 * ou le motif de son indisponibilité (code stable) quand sa lecture a échoué.
 */
public record IndicateurTableauVue(IndicateurPilotage indicateur, Bornes bornes, Optional<MesureIndicateur> mesure,
                                   Optional<String> motif) {

    /** Période de l'indicateur, période comparée et nombre de sites comptés. */
    public record Bornes(Periode periode, Optional<Periode> periodeComparee, int nombreSites) {

        public Bornes {
            Objects.requireNonNull(periode, "periode");
            Objects.requireNonNull(periodeComparee, "periodeComparee");
        }
    }

    public IndicateurTableauVue {
        Objects.requireNonNull(indicateur, "indicateur");
        Objects.requireNonNull(bornes, "bornes");
        Objects.requireNonNull(mesure, "mesure");
        Objects.requireNonNull(motif, "motif");
    }

    public EtatIndicateur etat() {
        return mesure.isPresent() ? EtatIndicateur.DISPONIBLE : EtatIndicateur.INDISPONIBLE;
    }
}
