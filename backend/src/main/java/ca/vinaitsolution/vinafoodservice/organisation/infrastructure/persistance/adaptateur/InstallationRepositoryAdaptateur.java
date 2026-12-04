package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur.OrganisationLigneMappeur;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.time.LocalDate;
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
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new CodeDejaUtilise(CodeDejaUtilise.INSTALLATION);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Installation installation) {
        portee.appliquer(installation.locataire());
        LocalDate fermeture = installation.periode().activeAu().orElse(null);
        jdbc.sql(OrganisationSql.FERMETURE).param("activeAu", fermeture, Types.DATE)
                .param("locataire", installation.locataire().valeur()).param("id", installation.id().valeur())
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Installation> charger(LocataireId locataire, InstallationId id) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.INSTALLATION).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> OrganisationLigneMappeur.installation(ligne)).optional();
    }
}
