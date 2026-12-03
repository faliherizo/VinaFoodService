package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL → agrégat ou vues. */
public final class OrganisationLigneMappeur {

    private OrganisationLigneMappeur() {
    }

    public static Installation installation(ResultSet ligne) throws SQLException {
        Installation installation = new Installation(new InstallationId(ligne.getObject("id", UUID.class)),
                new LocataireId(ligne.getObject("locataire_id", UUID.class)),
                new Description(new CodeStructure(ligne.getString("code")), new NomStructure(ligne.getString("nom"))),
                new PeriodeActivite(ligne.getObject("active_du", LocalDate.class),
                        Optional.ofNullable(ligne.getObject("active_au", LocalDate.class))));
        Optional.ofNullable(ligne.getObject("type_installation_id", UUID.class)).map(TypeInstallationId::new)
                .ifPresent(installation::classer);
        return installation;
    }

    public static InstallationVue vue(ResultSet ligne) throws SQLException {
        return new InstallationVue(ligne.getObject("id", UUID.class), ligne.getString("code"), ligne.getString("nom"),
                ligne.getObject("active_du", LocalDate.class),
                Optional.ofNullable(ligne.getObject("active_au", LocalDate.class)), ligne.getBoolean("est_active"),
                Optional.ofNullable(ligne.getObject("type_installation_id", UUID.class)));
    }

    public static UniteVue unite(ResultSet ligne) throws SQLException {
        return new UniteVue(ligne.getObject("id", UUID.class), ligne.getObject("installation_id", UUID.class),
                ligne.getString("code"), ligne.getString("nom"));
    }
}
