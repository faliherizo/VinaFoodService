package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.AffectationSiteDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.PartenairePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Affectations des prestataires en JPA sous la portée du tenant ; une affectation se lit toujours sous son partenaire. */
@Repository
public class AffectationRepositoryAdaptateur implements AffectationRepository {

    private final AffectationSiteDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AffectationRepositoryAdaptateur(AffectationSiteDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(AffectationSite affectation) {
        portee.appliquer(affectation.locataire());
        entites.persist(PartenairePersistanceMappeur.jpa(affectation));
        entites.flush();
    }

    @Override
    @Transactional
    public void terminer(AffectationSite affectation) {
        portee.appliquer(affectation.locataire());
        if (depot.terminer(PartenairePersistanceMappeur.jpa(affectation)) == 0) {
            throw new AffectationRefusee(AffectationRefusee.TERMINEE);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AffectationSite> charger(LocataireId locataire, PartenaireId partenaire, AffectationId affectation) {
        portee.appliquer(locataire);
        return depot.duPartenaire(locataire.valeur(), partenaire.valeur(), affectation.valeur()).map(PartenairePersistanceMappeur::affectation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffectationSite> duSite(LocataireId locataire, InstallationId installation) {
        portee.appliquer(locataire);
        return depot.duSite(locataire.valeur(), installation.valeur()).stream().map(PartenairePersistanceMappeur::affectation).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffectationSite> duPartenaireAuSite(LocataireId locataire, PartenaireId partenaire, InstallationId installation) {
        portee.appliquer(locataire);
        return depot.duPartenaireAuSite(locataire.valeur(), partenaire.valeur(), installation.valeur()).stream()
                .map(PartenairePersistanceMappeur::affectation).toList();
    }
}
