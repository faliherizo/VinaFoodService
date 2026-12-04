package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CleInstallation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/** Lignes SQL → agrégat ou vues. */
public final class OrganisationLigneMappeur {

    private OrganisationLigneMappeur() {
    }

    public static Installation installation(ResultSet ligne) throws SQLException {
        Implantation implantation = new Implantation(new PeriodeActivite(ligne.getObject("active_du", LocalDate.class),
                Optional.ofNullable(ligne.getObject("active_au", LocalDate.class))), new FuseauHoraire(ligne.getString("fuseau")),
                Optional.ofNullable(ligne.getObject("region_id", UUID.class)).map(RegionId::new),
                Optional.ofNullable(ligne.getObject("capacite", Integer.class)).map(Capacite::new));
        CleInstallation cle = new CleInstallation(new LocataireId(ligne.getObject("locataire_id", UUID.class)),
                new InstallationId(ligne.getObject("id", UUID.class)));
        Installation installation = new Installation(cle,
                new Description(new CodeStructure(ligne.getString("code")), new NomStructure(ligne.getString("nom"))), implantation,
                revision(ligne));
        Optional.ofNullable(ligne.getObject("type_installation_id", UUID.class)).map(TypeInstallationId::new)
                .ifPresent(installation::classer);
        return installation;
    }

    /** Version, auteur (absent avant le suivi des versions) et instant de la version courante (ADR 0040). */
    private static Revision revision(ResultSet ligne) throws SQLException {
        return new Revision(new VersionAgregat(ligne.getLong("version")),
                Optional.ofNullable(ligne.getString("modifie_par")).map(Acteur::new),
                ligne.getObject("modifie_le", OffsetDateTime.class).toInstant());
    }

    public static InstallationVue vue(ResultSet ligne) throws SQLException {
        Integer capacite = ligne.getObject("capacite", Integer.class);
        return new InstallationVue(ligne.getObject("id", UUID.class), ligne.getString("code"), ligne.getString("nom"),
                new InstallationVue.Periode(ligne.getObject("active_du", LocalDate.class),
                        Optional.ofNullable(ligne.getObject("active_au", LocalDate.class))),
                ligne.getBoolean("est_active"), Optional.ofNullable(ligne.getObject("type_installation_id", UUID.class)),
                new InstallationVue.Implantation(Optional.ofNullable(ligne.getObject("region_id", UUID.class)),
                        ligne.getString("fuseau"), capacite == null ? OptionalInt.empty() : OptionalInt.of(capacite)),
                ligne.getLong("version"));
    }

    public static LieuStockageVue lieuStockage(ResultSet ligne) throws SQLException {
        return new LieuStockageVue(ligne.getObject("id", UUID.class), ligne.getObject("installation_id", UUID.class),
                ligne.getString("code"), ligne.getString("nom"), Optional.ofNullable(ligne.getObject("type_lieu_id", UUID.class)));
    }

    public static RegionVue region(ResultSet ligne) throws SQLException {
        return new RegionVue(ligne.getObject("id", UUID.class), ligne.getString("code"), ligne.getString("nom"));
    }
}
