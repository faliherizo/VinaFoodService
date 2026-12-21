package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.RegionDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.OrganisationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Régions en JPA (ADR 0009, 0189) sous la portée du tenant : une région d'un autre tenant n'existe pas. */
@Repository
public class RegionRepositoryAdaptateur implements RegionRepository {

    private final RegionDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public RegionRepositoryAdaptateur(RegionDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Region region) {
        portee.appliquer(region.locataire());
        try {
            entites.persist(OrganisationPersistanceMappeur.jpa(region));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, () -> new CodeDejaUtilise(CodeDejaUtilise.REGION));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existe(LocataireId locataire, RegionId region) {
        portee.appliquer(locataire);
        return depot.existsByLocataireIdAndId(locataire.valeur(), region.valeur());
    }
}
