package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CodeDenreeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.depot.DenreeDepot;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.DenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.mappeur.CataloguePersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant : {@link PorteeLocataire} avant tout appel, dans la même
 * transaction. La mise à jour est conditionnelle (ADR 0040) : la ligne de la denrée est relue verrouillée
 * ({@code SELECT … FOR UPDATE}) et sa version comparée à la version lue avant toute écriture, si bien que deux écritures parties de
 * la même version ne peuvent réussir toutes deux. Les violations d'unicité sont traduites ici même, par contrainte.
 */
@Repository
public class DenreeRepositoryAdaptateur implements DenreeRepository {

    static final String CODE_UNIQUE = "denree_code_uk";
    static final String ARTICLE_UNIQUE = "article_fournisseur_code_uk";

    private final DenreeDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public DenreeRepositoryAdaptateur(DenreeDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Denree denree) {
        portee.appliquer(denree.locataire());
        try {
            entites.persist(CataloguePersistanceMappeur.enregistrement(denree));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw traduire(erreur);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Denree> charger(LocataireId locataire, DenreeId denree) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), denree.valeur()).map(CataloguePersistanceMappeur::denree);
    }

    @Override
    @Transactional
    public void mettreAJour(Denree denree, VersionAgregat versionLue) {
        portee.appliquer(denree.locataire());
        DenreeJpa courante = depot.findByLocataireIdAndId(denree.locataire().valeur(), denree.id().valeur())
                .orElseThrow(DenreeIntrouvable::new);
        entites.refresh(courante, LockModeType.PESSIMISTIC_WRITE);
        if (courante.suivi().version() != versionLue.numero()) {
            throw CataloguePersistanceMappeur.revision(courante.suivi()).concurrente();
        }
        try {
            entites.merge(CataloguePersistanceMappeur.enregistrement(denree));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw traduire(erreur);
        }
    }

    /** Violation d'unicité nommée par sa contrainte : code produit, ou produit du fournisseur déjà référencé. */
    static RuntimeException traduire(RuntimeException erreur) {
        if (!ViolationUnicite.estEnCause(erreur)) {
            return erreur;
        }
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation && ARTICLE_UNIQUE.equals(violation.getConstraintName())) {
                return new ArticleDejaReference();
            }
        }
        return new CodeDenreeDejaUtilise();
    }
}
