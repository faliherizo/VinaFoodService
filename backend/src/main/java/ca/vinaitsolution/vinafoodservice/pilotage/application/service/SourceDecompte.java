package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CyclesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DecompteSitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Indicateur qui somme un décompte par site : cycles de menus soumis à la validation (VF-08), ou présences prévues du jour par la
 * stratégie de prévision du tenant (VF-16).
 */
public record SourceDecompte(Function<DemandeMesure, List<DecompteSitePilotageVue>> lecture) implements SourceIndicateur {

    public SourceDecompte {
        Objects.requireNonNull(lecture, "lecture");
    }

    public static SourceDecompte cyclesEnValidation(CyclesPilotage cycles) {
        return new SourceDecompte(demande -> cycles.enValidation(demande.locataire(), demande.sites()));
    }

    public static SourceDecompte presencesDuJour(PresencesPilotage presences) {
        return new SourceDecompte(demande -> presences.presences(demande.locataire(), demande.sites(), demande.aujourdhui()));
    }

    @Override
    public MesureIndicateur mesurer(DemandeMesure demande) {
        return MesureIndicateur.somme(lecture.apply(demande).stream().collect(Collectors.toMap(DecompteSitePilotageVue::siteId,
                site -> BigDecimal.valueOf(site.nombre()), BigDecimal::add)), List.of());
    }
}
