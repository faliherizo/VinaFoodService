package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AxeConsolidation;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.util.Objects;
import java.util.Optional;

/** Rapport de coûts produit (EF-13 à EF-16) : paramètres retenus, total, page des lignes consolidées et facteurs publiés. */
public record RapportCoutsVue(Cadre cadre, LigneRapportVue total, Page<LigneRapportVue> lignes, ExplicationVue explication) {

    /** Rapport, périodicité, axe et périodes retenus. */
    public record Cadre(TypeRapport rapport, Periodicite periodicite, AxeConsolidation axe, Periodes periodes) {
    }

    /** Période A et période B de comparaison (facultative). */
    public record Periodes(Periode a, Optional<Periode> b) {
    }

    public RapportCoutsVue {
        Objects.requireNonNull(cadre, "cadre");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(lignes, "lignes");
        Objects.requireNonNull(explication, "explication");
    }
}
