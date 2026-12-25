package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ClassementsPertesPilotageContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

/**
 * Le contrat des causes et des catégories de pertes vues du pilotage sur PostgreSQL (VF-98) : catalogue désigné par le tenant pour le
 * rôle publié par la production, valeurs lues par les ports publiés du référentiel, sous la RLS.
 */
class ClassementsPertesPilotageAdaptateurTest extends IntegrationPostgres implements ClassementsPertesPilotageContrat {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private ClassementsPertesPilotage classements;

    private final JdbcClient base = proprietaire();

    @Override
    public ClassementsPertesPilotage classements() {
        return classements;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void designer(LocataireId locataire, String role, Map<UUID, Map<String, String>> valeurs) {
        UUID catalogue = UUID.randomUUID();
        base.sql("""
                INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
                VALUES (:t, :id, :code, '{"fr-CA": "Catalogue"}'::jsonb)
                """).param("t", locataire.valeur()).param("id", catalogue).param("code", role).update();
        valeurs.forEach((id, libelles) -> base.sql("""
                INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
                VALUES (:t, :id, :catalogue, :code, CAST(:libelles AS jsonb), 1, DATE '2020-01-01')
                """).param("t", locataire.valeur()).param("id", id).param("catalogue", catalogue)
                .param("code", id.toString().substring(0, 8)).param("libelles", JSON.writeValueAsString(libelles)).update());
        base.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (:t, :role, :catalogue)")
                .param("t", locataire.valeur()).param("role", role).param("catalogue", catalogue).update();
    }
}
