package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Données de test du module organisation. */
public final class OrganisationFabrique {

    public static final LocalDate OUVERTURE = LocalDate.parse("2020-01-01");
    public static final FuseauHoraire FUSEAU = new FuseauHoraire("America/Toronto");

    private OrganisationFabrique() {
    }

    public static Installation installation(LocataireId locataire, String code) {
        return new Installation(new InstallationId(UUID.randomUUID()), locataire,
                new Description(new CodeStructure(code), new NomStructure("Site " + code)), Implantation.ouverteLe(OUVERTURE, FUSEAU));
    }

    public static Description description(String code) {
        return new Description(new CodeStructure(code), new NomStructure("Structure " + code));
    }

    public static OrganisationPartenaire partenaire(LocataireId locataire, NaturePartenaire nature, String code) {
        return new OrganisationPartenaire(new PartenaireId(UUID.randomUUID()), locataire, nature, description(code), Optional.empty());
    }

    public static PeriodeAffectation periode(String debut, String fin) {
        return new PeriodeAffectation(LocalDate.parse(debut), Optional.ofNullable(fin).map(LocalDate::parse));
    }

    public static Region region(LocataireId locataire, String code) {
        return new Region(new RegionId(UUID.randomUUID()), locataire, description(code));
    }
}
