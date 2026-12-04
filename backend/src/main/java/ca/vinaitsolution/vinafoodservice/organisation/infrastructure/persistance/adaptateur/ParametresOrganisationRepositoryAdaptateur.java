package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Une ligne par tenant, créée à la première désignation (insertion ou mise à jour). */
@Repository
public class ParametresOrganisationRepositoryAdaptateur implements ParametresOrganisationRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ParametresOrganisationRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresOrganisation charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.PARAMETRES).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new ParametresOrganisation(locataire, designes(ligne)))
                .optional().orElseGet(() -> ParametresOrganisation.initiaux(locataire));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresOrganisation parametres) {
        portee.appliquer(parametres.locataire());
        jdbc.sql(OrganisationSql.ENREGISTREMENT_PARAMETRES).param("locataire", parametres.locataire().valeur())
                .param("site", designe(parametres, UsageCatalogue.TYPES_SITE), Types.OTHER)
                .param("lieux", designe(parametres, UsageCatalogue.TYPES_LIEU), Types.OTHER)
                .update();
    }

    private static Map<UsageCatalogue, CatalogueTypesId> designes(ResultSet ligne) throws SQLException {
        Map<UsageCatalogue, CatalogueTypesId> designes = new EnumMap<>(UsageCatalogue.class);
        Optional.ofNullable(ligne.getObject("catalogue_types_installation_id", UUID.class))
                .ifPresent(id -> designes.put(UsageCatalogue.TYPES_SITE, new CatalogueTypesId(id)));
        Optional.ofNullable(ligne.getObject("catalogue_types_lieu_id", UUID.class))
                .ifPresent(id -> designes.put(UsageCatalogue.TYPES_LIEU, new CatalogueTypesId(id)));
        return designes;
    }

    private static UUID designe(ParametresOrganisation parametres, UsageCatalogue usage) {
        return parametres.catalogue(usage).map(CatalogueTypesId::valeur).orElse(null);
    }
}
