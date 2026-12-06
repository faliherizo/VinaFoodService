package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Ce qu'une source d'alertes examine : le site, le jour, les paramètres du tenant et le code des unités. */
public record ContexteAlertes(LocataireId locataire, SitePilotageVue site, LocalDate aujourdhui, ParametresAlertes parametres,
                              Map<UUID, String> unites) {

    public ContexteAlertes {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(aujourdhui, "aujourdhui");
        Objects.requireNonNull(parametres, "parametres");
        unites = Map.copyOf(unites);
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
