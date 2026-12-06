package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Paramètres des alertes du tenant (EF-47) : réglage de chaque type avec ses bornes, niveaux critiques nommés, version. */
public record ParametresAlertesVue(List<ReglageAlerte> reglages, List<NiveauVue> niveaux, long version) {

    /** Niveau critique : denrée (nom et unité principale, vides si la denrée a disparu du catalogue), site, quantité. */
    public record NiveauVue(UUID denreeId, Optional<DenreePilotageVue> denree, Optional<UUID> siteId, BigDecimal quantite) {

        public NiveauVue {
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(quantite, "quantite");
        }
    }

    public ParametresAlertesVue {
        reglages = List.copyOf(reglages);
        niveaux = List.copyOf(niveaux);
    }
}
