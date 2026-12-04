package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.OrganisationLigneMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;

@Repository
public class InstallationRepositoryAdaptateur implements InstallationRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public InstallationRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Installation installation) {
        portee.appliquer(installation.locataire());
        try {
            jdbc.sql(OrganisationSql.INSERTION_INSTALLATION)
                    .param("locataire", installation.locataire().valeur()).param("id", installation.id().valeur())
                    .param("code", installation.description().code().valeur())
                    .param("nom", installation.description().nom().valeur())
                    .param("activeDu", installation.periode().activeDu())
                    .param("activeAu", installation.periode().activeAu().orElse(null), Types.DATE)
                    .param("type", installation.type().map(TypeInstallationId::valeur).orElse(null), Types.OTHER)
                    .param("region", installation.implantation().region().map(RegionId::valeur).orElse(null), Types.OTHER)
                    .param("fuseau", installation.implantation().fuseau().valeur())
                    .param("capacite", installation.implantation().capacite().map(Capacite::valeur).orElse(null), Types.INTEGER)
                    .param("version", installation.revision().version().numero()).param("auteur", auteur(installation.revision()))
                    .param("le", Timestamp.from(installation.revision().le()))
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeDejaUtilise(CodeDejaUtilise.INSTALLATION);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Installation installation, VersionAgregat versionLue) {
        portee.appliquer(installation.locataire());
        Implantation implantation = installation.implantation();
        Revision revision = installation.revision();
        int modifiees = jdbc.sql(OrganisationSql.MISE_A_JOUR_INSTALLATION)
                .param("nom", installation.description().nom().valeur())
                .param("region", implantation.region().map(RegionId::valeur).orElse(null), Types.OTHER)
                .param("fuseau", implantation.fuseau().valeur())
                .param("capacite", implantation.capacite().map(Capacite::valeur).orElse(null), Types.INTEGER)
                .param("activeAu", installation.periode().activeAu().orElse(null), Types.DATE)
                .param("version", revision.version().numero()).param("auteur", auteur(revision))
                .param("le", Timestamp.from(revision.le()))
                .param("locataire", installation.locataire().valeur()).param("id", installation.id().valeur())
                .param("versionLue", versionLue.numero())
                .update();
        if (modifiees == 0) {
            // Relue dans la même transaction : READ COMMITTED voit la version validée par l'écriture qui a précédé.
            throw charger(installation.locataire(), installation.id())
                    .<RuntimeException>map(courant -> courant.revision().concurrente())
                    .orElseGet(InstallationIntrouvable::new);
        }
    }

    private static String auteur(Revision revision) {
        return revision.auteur().map(Acteur::sujet).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Installation> charger(LocataireId locataire, InstallationId id) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.INSTALLATION).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> OrganisationLigneMappeur.installation(ligne)).optional();
    }
}
