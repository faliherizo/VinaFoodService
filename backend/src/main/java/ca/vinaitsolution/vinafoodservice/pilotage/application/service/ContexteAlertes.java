package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Ce qu'une source d'alertes examine : les sites où l'utilisateur détient toutes ses permissions — lus ensemble, en une lecture par
 * source (VF-34b, ADR 0163) —, le jour, les paramètres du tenant et le code des unités.
 */
public record ContexteAlertes(LocataireId locataire, List<SitePilotageVue> sites, LocalDate aujourdhui, ParametresAlertes parametres,
                              Map<UUID, String> unites) {

    public ContexteAlertes {
        Objects.requireNonNull(locataire, "locataire");
        sites = List.copyOf(sites);
        Objects.requireNonNull(aujourdhui, "aujourdhui");
        Objects.requireNonNull(parametres, "parametres");
        unites = Map.copyOf(unites);
    }

    /** Identifiants des sites examinés. */
    public Set<UUID> identifiants() {
        return sites.stream().map(SitePilotageVue::id).collect(Collectors.toSet());
    }

    public int seuil(TypeAlerte type) {
        return reglage(type).seuil();
    }

    public ReglageAlerte reglage(TypeAlerte type) {
        return parametres.reglage(type);
    }

    /** Code de l'unité (vide : portions, ou unité inconnue du catalogue désigné). */
    public Optional<String> unite(Optional<UUID> unite) {
        return unite.map(unites::get);
    }
}
