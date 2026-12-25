package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.critere.CriteresCycles;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CycleMenusDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RepasCycleDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CycleMenusJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.MenuPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Projections des cycles : pagination en base ; l'ensemble de sites reçu (déjà réduit par l'application) filtre la requête. */
@Component
public class CycleMenusLectureAdaptateur implements CycleMenusLecture {

    private final CycleMenusDepot depot;
    private final RepasCycleDepot repas;
    private final CycleMenusRepositoryAdaptateur.SuiviDepots suivis;
    private final PorteeLocataire portee;

    public CycleMenusLectureAdaptateur(CycleMenusDepot depot, RepasCycleDepot repas, CycleMenusRepositoryAdaptateur.SuiviDepots suivis,
                                       PorteeLocataire portee) {
        this.depot = depot;
        this.repas = repas;
        this.suivis = suivis;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CycleVue> cycles(LocataireId locataire, CriteresCycles criteres, Pagination pagination) {
        portee.appliquer(locataire);
        PageRequest demande = PageRequest.of(pagination.page() - 1, pagination.taille());
        Optional<Set<UUID>> sites = criteres.sites();
        org.springframework.data.domain.Page<CycleMenusJpa> lue = sites.isEmpty()
                ? depot.findByLocataireIdOrderByDebutDescIdAsc(locataire.valeur(), demande)
                : depot.findByLocataireIdAndSiteIdInOrderByDebutDescIdAsc(locataire.valeur(), sites.get(), demande);
        return new Page<>(lue.getContent().stream().map(MenuPersistanceMappeur::vue).toList(), pagination.page(),
                pagination.taille(), lue.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CycleDetailVue> cycle(LocataireId locataire, CycleId cycle) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), cycle.valeur()).map(ligne -> MenuPersistanceMappeur.detail(ligne,
                repas.findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(locataire.valeur(), cycle.valeur()),
                suivis.commentaires().findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(locataire.valeur(), cycle.valeur()),
                depot.findByLocataireIdAndPrecedenteId(locataire.valeur(), cycle.valeur()).map(CycleMenusJpa::id)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MenusDuCycleVue> menus(LocataireId locataire, CycleId cycle) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), cycle.valeur()).map(ligne -> MenuPersistanceMappeur.menus(ligne,
                repas.findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(locataire.valeur(), cycle.valeur()),
                suivis.regles().findByLocataireIdAndCycleIdOrderByRegleIdAsc(locataire.valeur(), cycle.valeur())));
    }
}
