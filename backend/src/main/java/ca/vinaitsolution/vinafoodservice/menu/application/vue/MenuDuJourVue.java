package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Menu du jour d'un site, tel que le résident le lit (VF-42, ADR 0170) : les sites qu'il peut consulter, le site et le jour lus, la
 * fenêtre de navigation, et le menu approuvé — repas par repas, mets avec type de plat et allergènes. Rien d'autre : ni coût, ni
 * cycle, ni personne.
 */
public record MenuDuJourVue(List<SiteLu> sites, Optional<Lecture> lecture) {

    /** Site consultable. */
    public record SiteLu(UUID id, String nom) {

        public SiteLu {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Site et jour lus, aujourd'hui, veille et lendemain dans la fenêtre, menu publié ou non et ses repas. */
    public record Lecture(SiteLu site, Jours jours, boolean publie, List<RepasDuJour> repas) {

        public Lecture {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jours, "jours");
            repas = List.copyOf(repas);
        }
    }

    /** Jour lu, aujourd'hui au fuseau du site, veille et lendemain s'ils sont dans la fenêtre. */
    public record Jours(LocalDate jour, LocalDate aujourdhui, Optional<LocalDate> precedent, Optional<LocalDate> suivant) {

        public Jours {
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(aujourdhui, "aujourdhui");
            Objects.requireNonNull(precedent, "precedent");
            Objects.requireNonNull(suivant, "suivant");
        }
    }

    /** Repas du jour : type de repas, ses libellés et ses mets dans l'ordre du menu. */
    public record RepasDuJour(UUID typeRepasId, Map<String, String> libelles, List<MetsDuJour> mets) {

        public RepasDuJour {
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            libelles = Map.copyOf(libelles);
            mets = List.copyOf(mets);
        }
    }

    /** Mets servi : nom, type de plat (absent si non classé) et allergènes calculés. */
    public record MetsDuJour(UUID recetteId, String nom, Optional<TypePlat> typePlat, List<AllergeneMenuVue> allergenes) {

        public MetsDuJour {
            Objects.requireNonNull(recetteId, "recetteId");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(typePlat, "typePlat");
            allergenes = List.copyOf(allergenes);
        }
    }

    /** Type de plat et ses libellés. */
    public record TypePlat(UUID id, Map<String, String> libelles) {

        public TypePlat {
            Objects.requireNonNull(id, "id");
            libelles = Map.copyOf(libelles);
        }
    }

    public MenuDuJourVue {
        sites = List.copyOf(sites);
        Objects.requireNonNull(lecture, "lecture");
    }
}
