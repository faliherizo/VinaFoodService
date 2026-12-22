package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeCatalogueDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot.CatalogueDepot;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.CataloguePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Catalogues en JPA et HQL (ADR 0189) : insertion par {@code persist} (code unique par tenant), modification des seules colonnes
 * permises sur la version lue (ADR 0040).
 */
@Repository
public class CatalogueRepositoryAdaptateur implements CatalogueRepository {

    private final CatalogueDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final CataloguePersistanceMappeur mappeur;

    public CatalogueRepositoryAdaptateur(CatalogueDepot depot, EntityManager entites, PorteeLocataire portee,
                                         CataloguePersistanceMappeur mappeur) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional
    public void ajouter(Catalogue catalogue) {
        portee.appliquer(catalogue.locataire());
        try {
            entites.persist(mappeur.jpa(catalogue));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, () -> new CodeCatalogueDejaUtilise(CodeCatalogueDejaUtilise.CATALOGUE));
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Catalogue catalogue, VersionAgregat versionLue) {
        portee.appliquer(catalogue.locataire());
        if (depot.mettreAJour(mappeur.jpa(catalogue), versionLue.numero()) == 0) {
            // Relue dans la même transaction, session vidée : READ COMMITTED voit la version validée par l'écriture qui a précédé.
            throw charger(catalogue.locataire(), catalogue.id()).<RuntimeException>map(courant -> courant.revision().concurrente())
                    .orElseGet(CatalogueIntrouvable::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Catalogue> charger(LocataireId locataire, CatalogueId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(mappeur::catalogue);
    }
}
