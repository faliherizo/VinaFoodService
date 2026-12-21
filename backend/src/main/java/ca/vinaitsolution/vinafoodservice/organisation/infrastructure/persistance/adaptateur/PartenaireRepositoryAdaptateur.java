package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.PartenaireDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.PartenairePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Organisations partenaires en JPA sous la portée du tenant : un partenaire d'un autre tenant n'existe pas. */
@Repository
public class PartenaireRepositoryAdaptateur implements PartenaireRepository {

    private final PartenaireDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PartenaireRepositoryAdaptateur(PartenaireDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(OrganisationPartenaire partenaire) {
        portee.appliquer(partenaire.locataire());
        try {
            entites.persist(PartenairePersistanceMappeur.jpa(partenaire));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, () -> new CodeDejaUtilise(CodeDejaUtilise.PARTENAIRE));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrganisationPartenaire> charger(LocataireId locataire, PartenaireId partenaire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), partenaire.valeur()).map(PartenairePersistanceMappeur::partenaire);
    }
}
