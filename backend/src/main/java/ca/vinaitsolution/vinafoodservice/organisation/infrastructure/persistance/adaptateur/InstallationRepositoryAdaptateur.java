package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.InstallationDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.OrganisationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Sites en JPA (ADR 0009, 0189) sous la portée du tenant ; mise à jour conditionnelle sur la version lue (ADR 0040). */
@Repository
public class InstallationRepositoryAdaptateur implements InstallationRepository {

    private final InstallationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public InstallationRepositoryAdaptateur(InstallationDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Installation installation) {
        portee.appliquer(installation.locataire());
        try {
            entites.persist(OrganisationPersistanceMappeur.jpa(installation));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, () -> new CodeDejaUtilise(CodeDejaUtilise.INSTALLATION));
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Installation installation, VersionAgregat versionLue) {
        portee.appliquer(installation.locataire());
        if (depot.mettreAJour(OrganisationPersistanceMappeur.jpa(installation), versionLue.numero()) == 0) {
            // Relue dans la même transaction : READ COMMITTED voit la version validée par l'écriture qui a précédé.
            throw charger(installation.locataire(), installation.id())
                    .<RuntimeException>map(courant -> courant.revision().concurrente())
                    .orElseGet(InstallationIntrouvable::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Installation> charger(LocataireId locataire, InstallationId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(OrganisationPersistanceMappeur::installation);
    }
}
