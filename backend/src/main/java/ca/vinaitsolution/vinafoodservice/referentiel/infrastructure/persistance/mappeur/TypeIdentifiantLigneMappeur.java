package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.enregistrement.TypeIdentifiantEnregistrement;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;

/** Ligne SQL ⇄ enregistrement ; les libellés JSONB passent par Jackson. */
@Component
public class TypeIdentifiantLigneMappeur implements RowMapper<TypeIdentifiantEnregistrement> {

    private static final TypeReference<Map<String, String>> LIBELLES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public TypeIdentifiantLigneMappeur(JsonMapper json) {
        this.json = json;
    }

    @Override
    public TypeIdentifiantEnregistrement mapRow(ResultSet ligne, int rang) throws SQLException {
        return new TypeIdentifiantEnregistrement(ligne.getObject("id", UUID.class),
                ligne.getObject("locataire_id", UUID.class), ligne.getString("code"),
                json.readValue(ligne.getString("libelles"), LIBELLES), ligne.getString("portee"),
                ligne.getString("algorithme_validation"), ligne.getString("parametre_validation"),
                ligne.getString("sensibilite"), ligne.getInt("caracteres_visibles"), ligne.getBoolean("est_unique"),
                ligne.getBoolean("exige_motif_demasquage"), ligne.getBoolean("est_actif"),
                ligne.getString("justification_activation"));
    }

    public String libelles(Map<String, String> libelles) {
        return json.writeValueAsString(libelles);
    }
}
