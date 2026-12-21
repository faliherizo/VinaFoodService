package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationPrestataireVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NumeroExterne;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.enregistrement.AffectationPrestataireEnregistrement;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.AffectationSiteJpa;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.PartenaireJpa;

import java.time.LocalDate;
import java.util.Optional;

/** Partenaires et affectations : entités JPA ⇄ domaine et vues. */
public final class PartenairePersistanceMappeur {

    private PartenairePersistanceMappeur() {
    }

    public static PartenaireJpa jpa(OrganisationPartenaire partenaire) {
        return new PartenaireJpa(new PartenaireJpa.Cle(partenaire.locataire().valeur(), partenaire.id().valeur()), partenaire.nature().name(),
                OrganisationPersistanceMappeur.description(partenaire.description()),
                partenaire.numeroExterne().map(NumeroExterne::valeur).orElse(null));
    }

    public static AffectationSiteJpa jpa(AffectationSite affectation) {
        return new AffectationSiteJpa(new AffectationSiteJpa.Cle(affectation.locataire().valeur(), affectation.id().valeur()),
                new AffectationSiteJpa.Rattachement(affectation.partenaire().valeur(), affectation.installation().valeur()),
                new AffectationSiteJpa.Periode(affectation.periode().debut(), affectation.periode().fin().orElse(null)));
    }

    public static OrganisationPartenaire partenaire(PartenaireJpa jpa) {
        return new OrganisationPartenaire(new PartenaireId(jpa.id()), new LocataireId(jpa.locataireId()),
                NaturePartenaire.valueOf(jpa.nature()), OrganisationPersistanceMappeur.description(jpa.description()),
                Optional.ofNullable(jpa.numeroExterne()).map(NumeroExterne::new));
    }

    public static AffectationSite affectation(AffectationSiteJpa jpa) {
        return new AffectationSite(new AffectationId(jpa.id()), new LocataireId(jpa.locataireId()),
                new PartenaireId(jpa.rattachement().partenaireId()), new InstallationId(jpa.rattachement().installationId()), periode(jpa));
    }

    public static PartenaireVue vue(PartenaireJpa jpa) {
        return new PartenaireVue(jpa.id(), jpa.description().code(), jpa.description().nom(), jpa.nature(),
                Optional.ofNullable(jpa.numeroExterne()));
    }

    public static AffectationVue vue(AffectationSiteJpa jpa, LocalDate aujourdhui) {
        PeriodeAffectation periode = periode(jpa);
        return new AffectationVue(jpa.id(), jpa.rattachement().installationId(), periode.debut(), periode.fin(), periode.etatLe(aujourdhui));
    }

    public static AffectationPrestataireVue vue(AffectationPrestataireEnregistrement ligne) {
        return new AffectationPrestataireVue(ligne.siteId(), ligne.prestataireId(), ligne.nom(), ligne.debut(), Optional.ofNullable(ligne.fin()));
    }

    private static PeriodeAffectation periode(AffectationSiteJpa jpa) {
        return new PeriodeAffectation(jpa.periode().debut(), Optional.ofNullable(jpa.periode().fin()));
    }
}
