package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.CycleMenusDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.MenuPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant : {@link PorteeLocataire} avant tout appel, dans la même
 * transaction ; {@code persist} pour créer, {@code merge} pour enregistrer l'état et les journées d'exception.
 */
@Repository
public class CycleMenusRepositoryAdaptateur implements CycleMenusRepository {

    private final CycleMenusDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CycleMenusRepositoryAdaptateur(CycleMenusDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(CycleMenus cycle) {
        portee.appliquer(cycle.locataire());
        entites.persist(MenuPersistanceMappeur.enregistrement(cycle));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CycleMenus> charger(LocataireId locataire, CycleId cycle) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), cycle.valeur()).map(MenuPersistanceMappeur::cycle);
    }

    @Override
    @Transactional
    public void mettreAJour(CycleMenus cycle) {
        portee.appliquer(cycle.locataire());
        entites.merge(MenuPersistanceMappeur.enregistrement(cycle));
        entites.flush();
    }
}
