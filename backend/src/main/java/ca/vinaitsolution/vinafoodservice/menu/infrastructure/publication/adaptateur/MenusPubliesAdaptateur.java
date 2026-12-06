package ca.vinaitsolution.vinafoodservice.menu.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MenusPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuPublieVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CycleMenusDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RepasCycleDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CycleMenusJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RepasCycleJpa;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié des menus approuvés : les cycles approuvés du site commencés au plus tard le dernier jour (au plus 20),
 * puis, pour chaque date, celui qui a commencé le plus récemment et le jour du cycle qui tombe ce jour-là ; ses repas composés sont lus
 * une fois par cycle retenu.
 */
@Component
public class MenusPubliesAdaptateur implements MenusPublies {

    private final CycleMenusDepot cycles;
    private final RepasCycleDepot repas;
    private final PorteeLocataire portee;

    public MenusPubliesAdaptateur(CycleMenusDepot cycles, RepasCycleDepot repas, PorteeLocataire portee) {
        this.cycles = cycles;
        this.repas = repas;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MenuPublieVue> menusApprouves(LocataireId locataire, String site, LocalDate du, LocalDate au) {
        Optional<UUID> identifiant = identifiant(site);
        if (identifiant.isEmpty() || au.isBefore(du)) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<CycleMenusJpa> approuves = cycles.findTop20ByLocataireIdAndSiteIdAndEtatAndDebutLessThanEqualOrderByDebutDescIdAsc(
                locataire.valeur(), identifiant.get(), EtatCycle.APPROUVE.name(), au);
        Map<UUID, Map<Integer, List<MenuPublieVue.Repas>>> composes = new HashMap<>();
        return du.datesUntil(au.plusDays(1)).flatMap(jour -> approuves.stream().filter(cycle -> !cycle.debut().isAfter(jour)).findFirst()
                .flatMap(cycle -> menu(locataire, cycle, jour, composes)).stream()).toList();
    }

    private Optional<MenuPublieVue> menu(LocataireId locataire, CycleMenusJpa cycle, LocalDate jour,
                                         Map<UUID, Map<Integer, List<MenuPublieVue.Repas>>> composes) {
        OptionalInt jourCycle = new DureeCycle(cycle.dureeJours()).jourDuCycle(cycle.debut(), jour);
        if (jourCycle.isEmpty()) {
            return Optional.empty();
        }
        Map<Integer, List<MenuPublieVue.Repas>> parJour = composes.computeIfAbsent(cycle.id(), id -> repasDuCycle(locataire, id));
        return Optional.of(new MenuPublieVue(jour, cycle.id(), jourCycle.getAsInt(), parJour.getOrDefault(jourCycle.getAsInt(), List.of())));
    }

    private Map<Integer, List<MenuPublieVue.Repas>> repasDuCycle(LocataireId locataire, UUID cycle) {
        return repas.findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(locataire.valeur(), cycle).stream()
                .collect(Collectors.groupingBy(RepasCycleJpa::jour,
                        Collectors.mapping(ligne -> new MenuPublieVue.Repas(ligne.typeRepasId(), ligne.choix()), Collectors.toList())));
    }

    /** Un identifiant absent ou mal formé ne désigne aucun site (contrat du port) : vide, jamais une exception. */
    private static Optional<UUID> identifiant(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
