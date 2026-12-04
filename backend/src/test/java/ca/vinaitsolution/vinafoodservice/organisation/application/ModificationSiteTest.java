package ca.vinaitsolution.vinafoodservice.organisation.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.FermerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.ModifierInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.FermerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.ModifierInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.FermetureRefusee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationFermee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NaturePartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.InstallationRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.PartenaireMemoire;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Modification d'un site sous verrou optimiste et effet de sa fermeture sur les affectations (VF-01d). */
class ModificationSiteTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-10T15:00:00Z");
    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final LocalDate FERMETURE = LocalDate.parse("2027-03-31");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final InstallationRepositoryMemoire sites = new InstallationRepositoryMemoire();
    private final PartenaireMemoire partenaires = new PartenaireMemoire();
    private final ModifierInstallationGestionnaire modification = new ModifierInstallationGestionnaire(sites, sites, horloge(),
            TOUT_LE_TENANT);
    private final FermerInstallationGestionnaire fermeture = new FermerInstallationGestionnaire(sites, partenaires, horloge(),
            TOUT_LE_TENANT);
    private final Installation site = OrganisationFabrique.installation(locataire, "CAMP");

    @Test
    void doitModifierLeSiteSurLaVersionLueEtRendreLaSuivante() {
        // Arrange
        sites.ajouter(site);
        Region sud = OrganisationFabrique.region(locataire, "SUD");
        sites.ajouter(sud);
        ModifierInstallationCommande commande = commande(locataire, VersionAgregat.INITIALE, "Camp du lac",
                new ModifierInstallationCommande.Reglage(Optional.of("America/Vancouver"), Optional.of(sud.id().valeur()),
                        OptionalInt.of(80)));

        // Act
        VersionAgregat nouvelle = modification.traiter(commande);

        // Assert
        assertThat(nouvelle).isEqualTo(new VersionAgregat(1));
        assertThat(sites.charger(locataire, site.id())).get().satisfies(relu -> {
            assertThat(relu.description().nom()).isEqualTo(new NomStructure("Camp du lac"));
            assertThat(relu.implantation().fuseau()).isEqualTo(new FuseauHoraire("America/Vancouver"));
            assertThat(relu.implantation().region()).contains(sud.id());
            assertThat(relu.implantation().capacite()).contains(new Capacite(80));
            assertThat(relu.revision().auteur()).contains(OrganisationFabrique.AUTEUR);
            assertThat(relu.revision().le()).isEqualTo(MAINTENANT);
        });
    }

    @Test
    void doitRapporterToutesLesErreursDeSaisieEnUnePasse() {
        // Arrange
        sites.ajouter(site);
        ModifierInstallationCommande commande = commande(locataire, VersionAgregat.INITIALE, "C",
                new ModifierInstallationCommande.Reglage(Optional.of("Lune/Base"), Optional.of(UUID.randomUUID()), OptionalInt.of(0)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nom", "organisation.nom-invalide"),
                        new ErreurChamp("fuseau", "organisation.fuseau-invalide"),
                        new ErreurChamp("capacite", "organisation.capacite-invalide"),
                        new ErreurChamp("regionId", "organisation.installation.region-inconnue"));
    }

    @Test
    void doitExigerLeFuseauEtRetirerRegionEtCapaciteAbsentes() {
        // Arrange
        sites.ajouter(site);
        ModifierInstallationCommande sansFuseau = commande(locataire, VersionAgregat.INITIALE, "Camp du lac",
                new ModifierInstallationCommande.Reglage(Optional.empty(), Optional.empty(), OptionalInt.empty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(sansFuseau))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fuseau", "organisation.fuseau-invalide"));
    }

    @Test
    void doitRefuserUneModificationPrepareeSurUneVersionDepassee() {
        // Arrange
        sites.ajouter(site);
        modification.traiter(commande(locataire, VersionAgregat.INITIALE, "Camp du lac", reglage()));

        // Act
        Throwable refus = catchThrowable(() -> modification.traiter(commande(locataire, VersionAgregat.INITIALE, "Autre nom",
                reglage())));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(OrganisationFabrique.AUTEUR.sujet()));
        assertThat(sites.charger(locataire, site.id())).get().extracting(relu -> relu.description().nom())
                .isEqualTo(new NomStructure("Camp du lac"));
    }

    @Test
    void doitRendreIntrouvableUnSiteDUnAutreTenant() {
        // Arrange
        sites.ajouter(site);
        ModifierInstallationCommande commande = commande(new LocataireId(UUID.randomUUID()), VersionAgregat.INITIALE, "Camp du lac",
                reglage());

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsDeLaPorteeDAdministration() {
        // Arrange
        sites.ajouter(site);
        ModifierInstallationGestionnaire limitee = new ModifierInstallationGestionnaire(sites, sites, horloge(), AUCUN_SITE);

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> limitee.traiter(
                commande(locataire, VersionAgregat.INITIALE, "Camp du lac", reglage())));
    }

    @Test
    void doitTerminerLesAffectationsOuvertesALaFermetureEtFaireAvancerLaVersion() {
        // Arrange
        sites.ajouter(site);
        affecter("2026-01-01", null);
        affecter("2025-01-01", "2025-12-31");

        // Act
        fermeture.traiter(new FermerInstallationCommande(locataire, site.id(), FERMETURE, OrganisationFabrique.AUTEUR));

        // Assert
        assertThat(partenaires.duSite(locataire, site.id())).extracting(affectation -> affectation.periode().fin())
                .containsExactly(Optional.of(LocalDate.parse("2025-12-31")), Optional.of(FERMETURE));
        assertThat(sites.charger(locataire, site.id())).get().satisfies(relu -> {
            assertThat(relu.periode().activeAu()).contains(FERMETURE);
            assertThat(relu.revision().version()).isEqualTo(new VersionAgregat(1));
        });
    }

    @Test
    void doitRefuserUneFermetureQuUneAffectationDepasseSansRienEcrire() {
        // Arrange
        sites.ajouter(site);
        affecter("2026-01-01", "2027-06-01");

        // Act
        Throwable refus = catchThrowable(() -> fermeture.traiter(
                new FermerInstallationCommande(locataire, site.id(), FERMETURE, OrganisationFabrique.AUTEUR)));

        // Assert
        assertThat(refus).isInstanceOf(FermetureRefusee.class);
        assertThat(sites.charger(locataire, site.id())).get().extracting(relu -> relu.periode().estFermee()).isEqualTo(false);
    }

    @Test
    void doitRefuserDeFermerUnSiteDejaFermeAvantDeConsulterSesAffectations() {
        // Arrange
        sites.ajouter(site);
        affecter("2026-01-01", null);
        fermeture.traiter(new FermerInstallationCommande(locataire, site.id(), FERMETURE, OrganisationFabrique.AUTEUR));

        // Act
        Throwable refus = catchThrowable(() -> fermeture.traiter(new FermerInstallationCommande(locataire, site.id(),
                LocalDate.parse("2025-06-01"), OrganisationFabrique.AUTEUR)));

        // Assert
        assertThat(refus).isInstanceOf(InstallationFermee.class);
    }

    private AffectationSite affecter(String debut, String fin) {
        OrganisationPartenaire prestataire = OrganisationFabrique.partenaire(locataire, NaturePartenaire.PRESTATAIRE,
                "P" + partenaires.duSite(locataire, site.id()).size());
        partenaires.ajouter(prestataire);
        AffectationSite affectation = prestataire.affecter(new AffectationId(UUID.randomUUID()), site,
                OrganisationFabrique.periode(debut, fin), List.of());
        partenaires.ajouter(affectation);
        return affectation;
    }

    private ModifierInstallationCommande commande(LocataireId tenant, VersionAgregat lue, String nom,
                                                  ModifierInstallationCommande.Reglage reglage) {
        return new ModifierInstallationCommande(tenant, site.id(), lue, nom, reglage, OrganisationFabrique.AUTEUR);
    }

    private static ModifierInstallationCommande.Reglage reglage() {
        return new ModifierInstallationCommande.Reglage(Optional.of("America/Toronto"), Optional.empty(), OptionalInt.empty());
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-10");
            }
        };
    }
}
