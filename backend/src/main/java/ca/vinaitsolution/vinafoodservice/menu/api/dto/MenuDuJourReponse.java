package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Menu du jour d'un site (VF-42, ADR 0170) : sites consultables, site et jour lus ({@code null} sans site consultable), aujourd'hui au
 * fuseau du site, veille et lendemain dans la fenêtre ({@code null} au-delà), menu publié ou non et ses repas. Ni coût, ni cycle, ni
 * personne.
 */
public record MenuDuJourReponse(SiteDuJourReponse site, List<SiteDuJourReponse> sites, LocalDate jour, LocalDate aujourdhui,
                                LocalDate precedent, LocalDate suivant, boolean publie, List<RepasDuJourReponse> repas) {

    /** Site consultable. */
    public record SiteDuJourReponse(UUID id, String nom) {
    }

    /** Repas du jour : type de repas, libellés par langue, mets dans l'ordre du menu. */
    public record RepasDuJourReponse(UUID typeRepasId, Map<String, String> libelles, List<MetsDuJourReponse> mets) {
    }

    /** Mets servi : nom, type de plat ({@code null} si non classé) et allergènes calculés. */
    public record MetsDuJourReponse(UUID recetteId, String nom, TypePlatDuJourReponse typePlat, List<AllergeneDuJourReponse> allergenes) {
    }

    /** Type de plat et libellés par langue. */
    public record TypePlatDuJourReponse(UUID id, Map<String, String> libelles) {
    }

    /** Allergène : valeur du catalogue du tenant, libellés par langue, présence ({@code CONTIENT} ou {@code TRACES}). */
    public record AllergeneDuJourReponse(UUID id, Map<String, String> libelles, String presence) {
    }
}
