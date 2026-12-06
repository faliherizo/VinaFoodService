package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSite;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PortionsServiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/** Portions servies d'un site, lues par le port publié de la production (VF-17, VF-31) et sommées par jour et par repas. */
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
    @LectureComposeeBornee(borne = "≤ 25 000 portions servies par mets d'un site")
    public List<ValeurRepasPilotageVue> portions(LocataireId locataire, CriteresJoursSite criteres) {
        Map<Repas, BigDecimal> parRepas = servies.servies(locataire, new PortionsServiesPubliees.Demande(criteres.site(), criteres.du(),
                criteres.au(), Set.of())).stream().collect(Collectors.toMap(servi -> new Repas(servi.jour(), servi.typeRepasId()),
                servi -> servi.servies(), BigDecimal::add, TreeMap::new));
        return parRepas.entrySet().stream().map(repas -> new ValeurRepasPilotageVue(repas.getKey().jour(), repas.getKey().type(),
                repas.getValue())).toList();
    }
}
