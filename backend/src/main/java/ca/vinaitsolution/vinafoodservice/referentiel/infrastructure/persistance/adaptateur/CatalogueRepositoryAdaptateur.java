package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeCatalogueDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.CatalogueLigneMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.sql.CatalogueSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Optional;

@Repository
public class CatalogueRepositoryAdaptateur implements CatalogueRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final CatalogueLigneMappeur lignes;

    public CatalogueRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee, CatalogueLigneMappeur lignes) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @Transactional
    public void ajouter(Catalogue catalogue) {
        portee.appliquer(catalogue.locataire());
        try {
            jdbc.sql(CatalogueSql.INSERTION_CATALOGUE).param("locataire", catalogue.locataire().valeur())
                    .param("id", catalogue.id().valeur()).param("code", catalogue.code().valeur())
                    .param("libelles", lignes.libelles(catalogue.libelles()))
                    .param("version", catalogue.revision().version().numero())
                    .param("auteur", auteur(catalogue.revision()))
                    .param("le", Timestamp.from(catalogue.revision().le()))
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeCatalogueDejaUtilise(CodeCatalogueDejaUtilise.CATALOGUE);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Catalogue catalogue, VersionAgregat versionLue) {
        portee.appliquer(catalogue.locataire());
        Revision revision = catalogue.revision();
        int modifiees = jdbc.sql(CatalogueSql.MISE_A_JOUR_CATALOGUE).param("libelles", lignes.libelles(catalogue.libelles()))
                .param("version", revision.version().numero()).param("auteur", auteur(revision))
                .param("le", Timestamp.from(revision.le()))
                .param("locataire", catalogue.locataire().valeur()).param("id", catalogue.id().valeur())
                .param("versionLue", versionLue.numero())
                .update();
        if (modifiees == 0) {
            // Relue dans la même transaction : READ COMMITTED voit la version validée par l'écriture qui a précédé.
            throw charger(catalogue.locataire(), catalogue.id()).<RuntimeException>map(courant -> courant.revision().concurrente())
                    .orElseGet(CatalogueIntrouvable::new);
        }
    }

    private static String auteur(Revision revision) {
        return revision.auteur().map(Acteur::sujet).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Catalogue> charger(LocataireId locataire, CatalogueId id) {
        portee.appliquer(locataire);
        return jdbc.sql(CatalogueSql.CATALOGUE).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> lignes.catalogue(ligne)).optional();
    }
}
