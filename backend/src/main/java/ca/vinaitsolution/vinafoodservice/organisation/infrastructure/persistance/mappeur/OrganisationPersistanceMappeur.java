package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.LieuStockage;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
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
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.DescriptionJpa;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.InstallationJpa;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.LieuStockageJpa;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.RegionJpa;

import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalInt;

/** Régions, sites et lieux de stockage : entités JPA ⇄ agrégats et vues. */
public final class OrganisationPersistanceMappeur {

    private OrganisationPersistanceMappeur() {
    }

    public static RegionJpa jpa(Region region) {
        return new RegionJpa(new RegionJpa.Cle(region.locataire().valeur(), region.id().valeur()), description(region.description()));
    }

    public static LieuStockageJpa jpa(LieuStockage lieu) {
        return new LieuStockageJpa(new LieuStockageJpa.Cle(lieu.locataire().valeur(), lieu.id().valeur()), lieu.installation().valeur(),
                description(lieu.description()), lieu.type().map(TypeLieuId::valeur).orElse(null));
    }

    public static InstallationJpa jpa(Installation installation) {
        Implantation implantation = installation.implantation();
        Revision revision = installation.revision();
        return new InstallationJpa(new InstallationJpa.Cle(installation.locataire().valeur(), installation.id().valeur()),
                description(installation.description()),
                new InstallationJpa.Situation(new InstallationJpa.Implantation(implantation.periode().activeDu(),
                        implantation.periode().activeAu().orElse(null), implantation.fuseau().valeur(),
                        implantation.region().map(RegionId::valeur).orElse(null),
                        implantation.capacite().map(Capacite::valeur).orElse(null)),
                        installation.type().map(TypeInstallationId::valeur).orElse(null)),
                new InstallationJpa.Revision(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElse(null), revision.le()));
    }

    public static DescriptionJpa description(Description description) {
        return new DescriptionJpa(description.code().valeur(), description.nom().valeur());
    }

    public static Description description(DescriptionJpa jpa) {
        return new Description(new CodeStructure(jpa.code()), new NomStructure(jpa.nom()));
    }

    public static Installation installation(InstallationJpa jpa) {
        InstallationJpa.Implantation situe = jpa.implantation();
        InstallationJpa.Revision revision = jpa.revision();
        Installation installation = new Installation(
                new CleInstallation(new LocataireId(jpa.locataireId()), new InstallationId(jpa.id())), description(jpa.description()),
                new Implantation(periode(situe), new FuseauHoraire(situe.fuseau()), Optional.ofNullable(situe.regionId()).map(RegionId::new),
                        Optional.ofNullable(situe.capacite()).map(Capacite::new)),
                new Revision(new VersionAgregat(revision.version()), Optional.ofNullable(revision.modifiePar()).map(Acteur::new),
                        revision.modifieLe()));
        Optional.ofNullable(jpa.typeId()).map(TypeInstallationId::new).ifPresent(installation::classer);
        return installation;
    }

    public static InstallationVue vue(InstallationJpa jpa, LocalDate jour) {
        InstallationJpa.Implantation situe = jpa.implantation();
        return new InstallationVue(jpa.id(), jpa.description().code(), jpa.description().nom(),
                new InstallationVue.Periode(situe.activeDu(), Optional.ofNullable(situe.activeAu())), periode(situe).estActiveLe(jour),
                Optional.ofNullable(jpa.typeId()), new InstallationVue.Implantation(Optional.ofNullable(situe.regionId()), situe.fuseau(),
                situe.capacite() == null ? OptionalInt.empty() : OptionalInt.of(situe.capacite())), jpa.revision().version());
    }

    public static LieuStockageVue vue(LieuStockageJpa jpa) {
        return new LieuStockageVue(jpa.id(), jpa.installationId(), jpa.description().code(), jpa.description().nom(),
                Optional.ofNullable(jpa.typeLieuId()));
    }

    public static RegionVue vue(RegionJpa jpa) {
        return new RegionVue(jpa.id(), jpa.description().code(), jpa.description().nom());
    }

    private static PeriodeActivite periode(InstallationJpa.Implantation situe) {
        return new PeriodeActivite(situe.activeDu(), Optional.ofNullable(situe.activeAu()));
    }
}
