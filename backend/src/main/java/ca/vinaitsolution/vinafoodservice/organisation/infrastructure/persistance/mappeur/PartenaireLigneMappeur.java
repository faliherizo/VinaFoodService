package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Lignes des tables {@code partenaire} et {@code affectation_site} ⇄ domaine et vues. */
public final class PartenaireLigneMappeur {

    private PartenaireLigneMappeur() {
    }

    public static OrganisationPartenaire partenaire(LocataireId locataire, ResultSet ligne) throws SQLException {
        return new OrganisationPartenaire(new PartenaireId(ligne.getObject("id", UUID.class)), locataire,
                NaturePartenaire.valueOf(ligne.getString("nature")),
                new Description(new CodeStructure(ligne.getString("code")), new NomStructure(ligne.getString("nom"))),
                Optional.ofNullable(ligne.getString("numero_externe")).map(NumeroExterne::new));
    }

    public static PartenaireVue vue(ResultSet ligne) throws SQLException {
        return new PartenaireVue(ligne.getObject("id", UUID.class), ligne.getString("code"), ligne.getString("nom"),
                ligne.getString("nature"), Optional.ofNullable(ligne.getString("numero_externe")));
    }

    public static AffectationSite affectation(LocataireId locataire, ResultSet ligne) throws SQLException {
        return new AffectationSite(new AffectationId(ligne.getObject("id", UUID.class)), locataire,
                new PartenaireId(ligne.getObject("partenaire_id", UUID.class)),
                new InstallationId(ligne.getObject("installation_id", UUID.class)),
                new PeriodeAffectation(ligne.getObject("debut", LocalDate.class), Optional.ofNullable(ligne.getObject("fin", LocalDate.class))));
    }

    public static AffectationVue affectationVue(ResultSet ligne, LocalDate aujourdhui) throws SQLException {
        PeriodeAffectation periode = new PeriodeAffectation(ligne.getObject("debut", LocalDate.class),
                Optional.ofNullable(ligne.getObject("fin", LocalDate.class)));
        return new AffectationVue(ligne.getObject("id", UUID.class), ligne.getObject("installation_id", UUID.class),
                periode.debut(), periode.fin(), periode.etatLe(aujourdhui));
    }
}
