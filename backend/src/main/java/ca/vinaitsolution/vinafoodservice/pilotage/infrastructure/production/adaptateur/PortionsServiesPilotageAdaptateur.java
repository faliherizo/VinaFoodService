package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PortionsServiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionServieVue;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Portions servies de plusieurs sites, lues en une fois par le port publié de la production (VF-17, VF-31, VF-34b) et sommées, pour
 * chaque site, par jour et par repas.
 */
@Component
public class PortionsServiesPilotageAdaptateur implements PortionsServiesPilotage {

    private final PortionsServiesPubliees servies;

    public PortionsServiesPilotageAdaptateur(PortionsServiesPubliees servies) {
        this.servies = servies;
    }

    /** Repas d'un jour. */
    private record Repas(LocalDate jour, UUID type) implements Comparable<Repas> {

        @Override
        public int compareTo(Repas autre) {
            int parJour = jour.compareTo(autre.jour);
            return parJour != 0 ? parJour : type.compareTo(autre.type);
        }
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 25 000 portions servies par mets")
    public Map<UUID, List<ValeurRepasPilotageVue>> portions(LocataireId locataire, CriteresJoursSites criteres) {
        Map<UUID, List<ValeurRepasPilotageVue>> parSite = new LinkedHashMap<>();
        servies.serviesDesSites(locataire, new PortionsServiesPubliees.DemandeSites(criteres.sites(), criteres.du(), criteres.au()))
                .forEach((site, lignes) -> parSite.put(site, sommes(lignes)));
        return parSite;
    }

    private static List<ValeurRepasPilotageVue> sommes(List<PortionServieVue> lignes) {
        Map<Repas, BigDecimal> parRepas = lignes.stream().collect(Collectors.toMap(servi -> new Repas(servi.jour(), servi.typeRepasId()),
                PortionServieVue::servies, BigDecimal::add, TreeMap::new));
        return parRepas.entrySet().stream().map(repas -> new ValeurRepasPilotageVue(repas.getKey().jour(), repas.getKey().type(),
                repas.getValue())).toList();
    }
}
