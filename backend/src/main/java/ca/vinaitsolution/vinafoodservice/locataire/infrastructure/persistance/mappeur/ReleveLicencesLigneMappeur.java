package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Ligne de {@code locataire.releve_licences} → vue (ADR 0114). */
public final class ReleveLicencesLigneMappeur {

    private ReleveLicencesLigneMappeur() {
    }

    public static ReleveLicencesVue vue(ResultSet ligne) throws SQLException {
        return new ReleveLicencesVue(ligne.getObject("jour", LocalDate.class), ligne.getLong("utilisateurs_actifs"),
                ligne.getLong("sites_actifs"), ligne.getObject("releve_le", OffsetDateTime.class).toInstant());
    }
}
