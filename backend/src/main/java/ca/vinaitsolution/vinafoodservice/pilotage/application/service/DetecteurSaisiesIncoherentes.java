package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PortionsServiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesReellesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Saisies incohérentes (EF-63) : un repas d'un jour examiné dont la production et la présence se contredisent — des portions
 * servies alors que la présence saisie est nulle, ou plus de N portions servies par convive présent. Facteurs : règle enfreinte,
 * présences, portions servies, portions par convive, seuil.
 */
public class DetecteurSaisiesIncoherentes implements DetecteurAnomalies {

    static final String SANS_PRESENCE = "PORTIONS_SANS_PRESENCE";
    static final String PAR_CONVIVE = "PORTIONS_PAR_CONVIVE";

    private final PresencesReellesPilotage presences;
    private final PortionsServiesPilotage portions;

    /** Présences et portions servies lues. */
    public record Sources(PresencesReellesPilotage presences, PortionsServiesPilotage portions) {
    }

    public DetecteurSaisiesIncoherentes(Sources sources) {
        this.presences = Objects.requireNonNull(sources.presences(), "presences");
        this.portions = Objects.requireNonNull(sources.portions(), "portions");
    }

    @Override
    public String code() {
        return "saisies-incoherentes";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.SAISIE_INCOHERENTE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_PREVISION, LECTURE_PRODUCTION);
    }

    /** Repas d'un jour : sa clé de lecture. */
    private record Repas(LocalDate jour, UUID type) {
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        CriteresJoursSites jours = new CriteresJoursSites(contexte.identifiants(), contexte.fenetre().depuis(),
                contexte.fenetre().aujourdhui());
        Map<UUID, List<ValeurRepasPilotageVue>> presentes = presences.presences(contexte.locataire(), jours);
        Map<UUID, List<ValeurRepasPilotageVue>> servies = portions.portions(contexte.locataire(), jours);
        return contexte.sites().stream().flatMap(site -> detecter(contexte, site.id(), presentes.getOrDefault(site.id(), List.of()),
                servies.getOrDefault(site.id(), List.of())).stream()).toList();
    }

    private List<Anomalie> detecter(ContexteDetection contexte, UUID site, List<ValeurRepasPilotageVue> presentes,
                                    List<ValeurRepasPilotageVue> servies) {
        Map<Repas, BigDecimal> presents = presentes.stream().collect(Collectors.toMap(
                valeur -> new Repas(valeur.jour(), valeur.typeRepasId()), ValeurRepasPilotageVue::valeur, BigDecimal::add));
        return servies.stream().flatMap(servi -> {
            Repas repas = new Repas(servi.jour(), servi.typeRepasId());
            return Optional.ofNullable(presents.get(repas)).flatMap(present -> regle(present, servi.valeur(), contexte.reglage().seuil()))
                    .map(regle -> anomalie(contexte, new Constat(site, servi, presents.get(repas)), regle)).stream();
        }).toList();
    }

    /** Repas servi d'un site et sa présence saisie. */
    private record Constat(UUID site, ValeurRepasPilotageVue servi, BigDecimal presences) {
    }

    static Optional<String> regle(BigDecimal presences, BigDecimal servies, int seuil) {
        if (presences.signum() == 0) {
            return servies.signum() > 0 ? Optional.of(SANS_PRESENCE) : Optional.empty();
        }
        return servies.compareTo(presences.multiply(BigDecimal.valueOf(seuil))) > 0 ? Optional.of(PAR_CONVIVE) : Optional.empty();
    }

    private Anomalie anomalie(ContexteDetection contexte, Constat constat, String regle) {
        ValeurRepasPilotageVue servi = constat.servi();
        BigDecimal presences = constat.presences();
        FacteursAnomalie facteurs = new FacteursAnomalie().texte("REGLE", regle).nombre("PRESENCES", presences)
                .nombre("PORTIONS_SERVIES", servi.valeur());
        if (presences.signum() > 0) {
            facteurs.nombre("PORTIONS_PAR_CONVIVE", servi.valeur().divide(presences, 2, RoundingMode.HALF_UP));
        }
        facteurs.entier("SEUIL_PORTIONS_PAR_CONVIVE", contexte.reglage().seuil());
        String cle = ObjetsSaisis.cleRepas(constat.site(), servi.jour(), servi.typeRepasId());
        return new Anomalie(new Anomalie.Constat(type(), PolitiqueGraviteAnomalies.incoherence(), regle), constat.site(),
                ObjetsSaisis.objet(NatureObjetAnomalie.PRODUCTION, cle, contexte.references().libelles()), servi.jour(), facteurs.liste(),
                NatureObjetAnomalie.PRODUCTION.faussees());
    }
}
