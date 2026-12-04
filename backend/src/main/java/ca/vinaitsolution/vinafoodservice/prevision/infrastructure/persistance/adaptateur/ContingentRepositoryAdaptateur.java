package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.NomContingentDejaUtilise;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.ContingentDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PrevisionPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant : {@link PorteeLocataire} avant tout appel, dans la même
 * transaction ; {@code persist} + {@code flush} pour traduire la violation d'unicité ici même.
 */
@Repository
public class ContingentRepositoryAdaptateur implements ContingentRepository {

    private final ContingentDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ContingentRepositoryAdaptateur(ContingentDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Contingent contingent) {
        portee.appliquer(contingent.locataire());
        try {
            entites.persist(PrevisionPersistanceMappeur.enregistrement(contingent));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomContingentDejaUtilise::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Contingent> charger(LocataireId locataire, ContingentId contingent) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), contingent.valeur()).map(PrevisionPersistanceMappeur::contingent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Contingent> lister(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findFirst200ByLocataireIdOrderByNomAscIdAsc(locataire.valeur()).stream()
                .map(PrevisionPersistanceMappeur::contingent).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long compterContingents(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.countByLocataireId(locataire.valeur());
    }
}
