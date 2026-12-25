package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.ModificationMenuDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ModificationMenuJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.MenuPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/** Historique des remplacements de repas : pagination en base, du plus récent au plus ancien. */
@Component
public class HistoriqueMenusLectureAdaptateur implements HistoriqueMenusLecture {

    private final ModificationMenuDepot depot;
    private final PorteeLocataire portee;

    public HistoriqueMenusLectureAdaptateur(ModificationMenuDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ModificationMenuVue> modifications(LocataireId locataire, CycleId cycle, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<ModificationMenuJpa> lue = depot.findByLocataireIdAndCycleIdOrderByLeDescIdAsc(
                locataire.valeur(), cycle.valeur(), PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(lue.getContent().stream().map(HistoriqueMenusLectureAdaptateur::vue).toList(), pagination.page(),
                pagination.taille(), lue.getTotalElements());
    }

    private static ModificationMenuVue vue(ModificationMenuJpa ligne) {
        ModificationMenuJpa.Changement changement = ligne.changement();
        ModificationMenuJpa.Variantes variantes = ligne.variantes();
        return new ModificationMenuVue(ligne.jour(), ligne.typeRepasId(), new ModificationMenuVue.Choix(changement.avant(),
                changement.apres(), MenuPersistanceMappeur.parMets(variantes.avant()), MenuPersistanceMappeur.parMets(variantes.apres()),
                Set.copyOf(changement.recommandesEcartes())),
                changement.motif(), changement.auteur(), changement.le());
    }
}
