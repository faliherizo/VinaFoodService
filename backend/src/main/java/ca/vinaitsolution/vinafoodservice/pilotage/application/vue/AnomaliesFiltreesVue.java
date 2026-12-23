package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Anomalies retenues par les filtres de l'écran, toutes pages confondues (EF-63) : critères appliqués, anomalies de la plus grave à
 * la moins grave, nombre encore à examiner, sites où l'utilisateur en lit, codes des détecteurs indisponibles. La liste les pagine,
 * l'export (VF-83) les rend toutes.
 */
public record AnomaliesFiltreesVue(Criteres criteres, List<AnomalieVue> anomalies, long aExaminer, List<SitePilotageVue> sites,
                                   Set<String> indisponibles) {

    /** Site, type et état demandés (sans état : les anomalies ouvertes), premier jour examiné. */
    public record Criteres(Optional<UUID> site, Optional<TypeAnomalie> type, Optional<EtatAnomalie> etat, LocalDate depuis) {

        public Criteres {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(depuis, "depuis");
        }
    }

    public AnomaliesFiltreesVue {
        Objects.requireNonNull(criteres, "criteres");
        anomalies = List.copyOf(anomalies);
        sites = List.copyOf(sites);
        indisponibles = Set.copyOf(indisponibles);
    }
}
