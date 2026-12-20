package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Tableau de bord d'un profil (EF-60) : profils offerts à l'utilisateur, profil affiché, ses périodes, les sites lisibles (choix du
 * site du terrain), le site affiché, les indicateurs dans l'ordre de la composition et le nom du profil du tenant qui la donne
 * (vide : composition par défaut, VF-52). Sans profil offert : vide.
 */
public record TableauDeBordPilotageVue(Optional<ProfilTableau> profil, List<ProfilTableau> profils, Cadrage cadrage,
                                       List<SitePilotageVue> sites, List<IndicateurTableauVue> indicateurs, Optional<String> composition) {

    /** Période du profil, période comparée et site affiché (terrain, ou site choisi). */
    public record Cadrage(Periode periode, Optional<Periode> periodeComparee, Optional<UUID> site) {

        public Cadrage {
            Objects.requireNonNull(periode, "periode");
            Objects.requireNonNull(periodeComparee, "periodeComparee");
            Objects.requireNonNull(site, "site");
        }
    }

    public TableauDeBordPilotageVue {
        Objects.requireNonNull(profil, "profil");
        profils = List.copyOf(profils);
        Objects.requireNonNull(cadrage, "cadrage");
        sites = List.copyOf(sites);
        indicateurs = List.copyOf(indicateurs);
        Objects.requireNonNull(composition, "composition");
    }

    /** Aucun indicateur lisible : aucun profil, la journée pour période. */
    public static TableauDeBordPilotageVue vide(LocalDate aujourdhui, Optional<String> composition) {
        return new TableauDeBordPilotageVue(Optional.empty(), List.of(), new Cadrage(new Periode(aujourdhui, aujourdhui),
                Optional.empty(), Optional.empty()), List.of(), List.of(), composition);
    }
}
