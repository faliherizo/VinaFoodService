package ca.vinaitsolution.vinafoodservice.synchronisation.application;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.SynchroniserLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.LirePaquetSiteRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.LirePaquetSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.ListerSitesSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.ListerSitesSynchronisationRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.SiteSynchronisableVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantCompteInventaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantConstatReception;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.SourcesPaquetSite;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.PaquetSiteVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ResultatOperationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception.SiteSynchronisationIntrouvable;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.StatutOperation;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.OperationsSynchroniseesMemoire;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.RegistresSiteFixes;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Rejeu d'un lot et téléchargement des données d'un site, sur doublures (VF-15, ADR 0102, 0153). */
class SynchronisationApplicationTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-06T12:00:00Z");
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur CHEF = new Acteur("chef-nord");
    private static final UUID SITE = UUID.randomUUID();

    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final OperationsSynchroniseesMemoire journal = new OperationsSynchroniseesMemoire();
    private final List<Object> recus = new ArrayList<>();
    private Optional<DureeHorsLigne> duree = Optional.empty();
    private Supplier<Long> reponseReception = () -> 3L;
    private Optional<Set<UUID>> sitesPermis = Optional.empty();
    private Optional<Set<UUID>> sitesRecus = Optional.empty();

    private final ReceptionsHorsLigne receptions = new ReceptionsHorsLigne() {
        @Override
        public List<ReceptionHorsLigneVue> enCours(LocataireId locataire, String siteId) {
            return List.of(new ReceptionHorsLigneVue(UUID.randomUUID(), "C-2026-0001", new ReceptionHorsLigneVue.Bon("BL-1",
                    LocalDate.of(2026, 12, 6)), 0, List.of()));
        }

        @Override
        public long constater(LocataireId locataire, Constat constat, Acteur auteur) {
            recus.add(constat);
            return reponseReception.get();
        }
    };

    private final ComptesHorsLigne comptes = new ComptesHorsLigne() {
        @Override
        public Optional<PriseHorsLigneVue> priseEnCours(LocataireId locataire, String siteId) {
            return Optional.of(new PriseHorsLigneVue(UUID.randomUUID(), MAINTENANT, List.of()));
        }

        @Override
        public void compter(LocataireId locataire, Compte compte, Acteur auteur) {
            recus.add(compte);
        }
    };

    private final UniteDeTravail unite = new UniteDeTravail() {
        @Override
        public <T> T executer(Supplier<T> travail) {
            return travail.get();
        }
    };

    private final AnnuaireAuteurs annuaire = (locataire, auteur) -> auteur.sujet().equals("collegue") ? Optional.of("Collègue Sud")
            : Optional.empty();

    private final SynchroniserLotGestionnaire gestionnaire = new SynchroniserLotGestionnaire(List.of(
            new ExecutantConstatReception(receptions), new ExecutantCompteInventaire(comptes)),
            new SynchroniserLotGestionnaire.Depots(journal, locataire -> duree),
            new SynchroniserLotGestionnaire.Services(unite, horloge, annuaire));

    private final PorteeUtilisateur portee = new PorteeUtilisateur() {
        @Override
        public Optional<Set<UUID>> installationsAutorisees(String permission) {
            return permission.equals(ReceptionsHorsLigne.PERMISSION) ? sitesRecus : sitesPermis;
        }
    };

    private final RepertoireInstallations installations = new RepertoireInstallations() {
        @Override
        public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
            return installationId.equals(SITE.toString()) ? Optional.of(site(SITE, "Camp nord", true)) : Optional.empty();
        }

        @Override
        public List<InstallationVue> installations(LocataireId locataire) {
            return List.of(site(SITE, "Camp nord", true), site(UUID.randomUUID(), "Camp fermé", false),
                    site(UUID.randomUUID(), "Chantier sud", true));
        }
    };

    private final ReferencesApprovisionnement references = locataire -> List.of(
            new MotifRetourVue(UUID.randomUUID(), "QUALITE", Map.of("fr-CA", "Qualité"), true),
            new MotifRetourVue(UUID.randomUUID(), "ANCIEN", Map.of("fr-CA", "Ancien"), false));

    private final LirePaquetSiteGestionnaire paquets = new LirePaquetSiteGestionnaire(new SourcesPaquetSite(
            installations, receptions, references, comptes, new RegistresSiteFixes().sources()), portee, locataire -> duree, horloge);

    @Test
    void doitAppliquerUnConstatEtRendreLaVersion() {
        // Act
        List<ResultatOperationVue> resultats = gestionnaire.traiter(lot(constat(UUID.randomUUID())));

        // Assert
        assertThat(resultats).singleElement().satisfies(resultat -> {
            assertThat(resultat.statut()).isEqualTo(StatutOperation.APPLIQUEE);
            assertThat(resultat.version()).contains(3L);
        });
        assertThat(recus).hasSize(1);
    }

    @Test
    void doitRendreDoublonUneCleDejaAppliquee() {
        // Arrange
        SynchroniserLotCommande.OperationSaisie operation = constat(UUID.randomUUID());
        gestionnaire.traiter(lot(operation));

        // Act
        List<ResultatOperationVue> resultats = gestionnaire.traiter(lot(operation));

        // Assert
        assertThat(resultats.getFirst().statut()).isEqualTo(StatutOperation.DOUBLON);
        assertThat(recus).hasSize(1);
    }

    @Test
    void doitRendreLeConflitAvecLAuteurDuServeur() {
        // Arrange
        reponseReception = () -> {
            throw new ModificationConcurrente(Optional.of("collegue"), MAINTENANT.minusSeconds(30));
        };

        // Act
        ResultatOperationVue resultat = gestionnaire.traiter(lot(constat(UUID.randomUUID()))).getFirst();

        // Assert
        assertThat(resultat.statut()).isEqualTo(StatutOperation.CONFLIT);
        assertThat(resultat.code()).contains(ModificationConcurrente.CODE);
        assertThat(resultat.conflit()).contains(new ResultatOperationVue.ConflitServeur(Optional.of("Collègue Sud"),
                MAINTENANT.minusSeconds(30)));
    }

    @Test
    void doitRendreLeConflitSansAuteurConnu() {
        // Arrange
        reponseReception = () -> {
            throw new ModificationConcurrente(Optional.empty(), MAINTENANT);
        };

        // Act
        ResultatOperationVue resultat = gestionnaire.traiter(lot(constat(UUID.randomUUID()))).getFirst();

        // Assert
        assertThat(resultat.conflit().orElseThrow().auteur()).isEmpty();
    }

    @Test
    void doitRendreLeConflitMetierDuModuleCible() {
        // Arrange
        reponseReception = () -> {
            throw new ConflitMetier("approvisionnement.reception.attestee");
        };

        // Act
        ResultatOperationVue resultat = gestionnaire.traiter(lot(constat(UUID.randomUUID()))).getFirst();

        // Assert
        assertThat(resultat.statut()).isEqualTo(StatutOperation.CONFLIT);
        assertThat(resultat.code()).contains("approvisionnement.reception.attestee");
        assertThat(resultat.conflit()).isEmpty();
    }

    @Test
    void doitRefuserAvecLePremierCodeDeLaValidation() {
        // Arrange
        reponseReception = () -> {
            throw ValidationEchouee.surLeChamp("motifRetourId", "approvisionnement.reception.motif-requis");
        };

        // Act
        ResultatOperationVue resultat = gestionnaire.traiter(lot(constat(UUID.randomUUID()))).getFirst();

        // Assert
        assertThat(resultat.statut()).isEqualTo(StatutOperation.REFUSEE);
        assertThat(resultat.code()).contains("approvisionnement.reception.motif-requis");
    }

    @Test
    void doitRefuserUneSaisieIntrouvable() {
        // Arrange
        reponseReception = () -> {
            throw new RessourceIntrouvable("approvisionnement.reception.introuvable");
        };

        // Act
        ResultatOperationVue resultat = gestionnaire.traiter(lot(constat(UUID.randomUUID()))).getFirst();

        // Assert
        assertThat(resultat.statut()).isEqualTo(StatutOperation.REFUSEE);
        assertThat(resultat.code()).contains("approvisionnement.reception.introuvable");
    }

    @Test
    void doitRefuserUneSaisiePlusAncienneQueLaDureeDuTenant() {
        // Arrange
        duree = Optional.of(new DureeHorsLigne(1));
        SynchroniserLotCommande.OperationSaisie ancienne = new SynchroniserLotCommande.OperationSaisie(new OperationId(UUID.randomUUID()),
                MAINTENANT.minus(Duration.ofHours(2)), constat(UUID.randomUUID()).charge());

        // Act
        ResultatOperationVue resultat = gestionnaire.traiter(lot(ancienne)).getFirst();

        // Assert
        assertThat(resultat.code()).contains("synchronisation.operation.expiree");
        assertThat(recus).isEmpty();
    }

    @Test
    void doitAppliquerUnCompteSansVersion() {
        // Act
        ResultatOperationVue resultat = gestionnaire.traiter(lot(compte())).getFirst();

        // Assert
        assertThat(resultat.statut()).isEqualTo(StatutOperation.APPLIQUEE);
        assertThat(resultat.version()).isEmpty();
        assertThat(recus).singleElement().isInstanceOf(ComptesHorsLigne.Compte.class);
    }

    @Test
    void doitExigerUnExecutantPourChaqueType() {
        // Arrange
        SynchroniserLotGestionnaire sansExecutant = new SynchroniserLotGestionnaire(List.of(),
                new SynchroniserLotGestionnaire.Depots(journal, locataire -> duree),
                new SynchroniserLotGestionnaire.Services(unite, horloge, annuaire));

        // Act & Assert
        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> sansExecutant.traiter(lot(compte())));
    }

    @Test
    void doitRefuserUnCompteALExecutantDesConstats() {
        // Arrange
        ExecutantConstatReception constats = new ExecutantConstatReception(receptions);

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> constats.executer(LOCATAIRE, compte().charge(), CHEF));
    }

    @Test
    void doitRefuserUnConstatALExecutantDesComptes() {
        // Arrange
        ExecutantCompteInventaire inventaire = new ExecutantCompteInventaire(comptes);

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> inventaire.executer(LOCATAIRE, constat(UUID.randomUUID()).charge(), CHEF));
    }

    @Test
    void doitTelechargerLeSiteAvecLaDureeParDefaut() {
        // Act
        PaquetSiteVue paquet = paquets.traiter(new LirePaquetSiteRequete(LOCATAIRE, SITE));

        // Assert
        assertThat(paquet.site()).isEqualTo(new PaquetSiteVue.SiteTelecharge(SITE, "Camp nord"));
        assertThat(paquet.validite()).isEqualTo(new PaquetSiteVue.Validite(MAINTENANT, MAINTENANT.plus(Duration.ofHours(72)), 72));
        assertThat(paquet.receptions()).hasSize(1);
        assertThat(paquet.motifsRetour()).extracting(MotifRetourVue::code).containsExactly("QUALITE");
        assertThat(paquet.prise()).isPresent();
    }

    @Test
    void doitNeJoindreQueCeQueLaPersonnePeutSaisir() {
        // Arrange
        sitesRecus = Optional.of(Set.of());
        sitesPermis = Optional.of(Set.of(SITE));
        duree = Optional.of(new DureeHorsLigne(8));

        // Act
        PaquetSiteVue paquet = paquets.traiter(new LirePaquetSiteRequete(LOCATAIRE, SITE));

        // Assert
        assertThat(paquet.receptions()).isEmpty();
        assertThat(paquet.motifsRetour()).isEmpty();
        assertThat(paquet.prise()).isPresent();
        assertThat(paquet.validite().dureeHeures()).isEqualTo(8);
    }

    @Test
    void doitNeJoindreAucunePriseSansLaPermissionDeCompter() {
        // Arrange
        sitesPermis = Optional.of(Set.of(SITE));
        PorteeUtilisateur sansCompte = permission -> permission.equals(ComptesHorsLigne.PERMISSION) ? Optional.of(Set.of())
                : Optional.empty();
        LirePaquetSiteGestionnaire lecteur = new LirePaquetSiteGestionnaire(new SourcesPaquetSite(installations,
                receptions, references, comptes, new RegistresSiteFixes().sources()), sansCompte, locataire -> duree, horloge);

        // Act
        PaquetSiteVue paquet = lecteur.traiter(new LirePaquetSiteRequete(LOCATAIRE, SITE));

        // Assert
        assertThat(paquet.prise()).isEmpty();
        assertThat(paquet.receptions()).hasSize(1);
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsPortee() {
        // Arrange
        sitesPermis = Optional.of(Set.of(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(SiteSynchronisationIntrouvable.class)
                .isThrownBy(() -> paquets.traiter(new LirePaquetSiteRequete(LOCATAIRE, SITE)));
    }

    @Test
    void doitRendreIntrouvableUnSiteInconnu() {
        // Act & Assert
        assertThatExceptionOfType(SiteSynchronisationIntrouvable.class)
                .isThrownBy(() -> paquets.traiter(new LirePaquetSiteRequete(LOCATAIRE, UUID.randomUUID())));
    }

    @Test
    void doitListerLesSitesActifsDeLaPortee() {
        // Arrange
        sitesPermis = Optional.of(Set.of(SITE));

        // Act
        List<SiteSynchronisableVue> sites = new ListerSitesSynchronisationGestionnaire(installations, portee)
                .traiter(new ListerSitesSynchronisationRequete(LOCATAIRE));

        // Assert
        assertThat(sites).containsExactly(new SiteSynchronisableVue(SITE, "Camp nord"));
    }

    private static InstallationVue site(UUID id, String nom, boolean estActive) {
        return new InstallationVue(id, "CODE", nom, new InstallationVue.Periode(LocalDate.of(2020, 1, 1), Optional.empty()), estActive,
                Optional.empty(), new InstallationVue.Implantation(Optional.empty(), "America/Toronto", OptionalInt.empty()), 0);
    }

    private static SynchroniserLotCommande lot(SynchroniserLotCommande.OperationSaisie operation) {
        return new SynchroniserLotCommande(LOCATAIRE, List.of(operation), CHEF);
    }

    private static SynchroniserLotCommande.OperationSaisie constat(UUID cle) {
        return new SynchroniserLotCommande.OperationSaisie(new OperationId(cle), MAINTENANT.minusSeconds(120),
                new SynchroniserLotCommande.ConstatReception(new ReceptionsHorsLigne.Constat(UUID.randomUUID(), UUID.randomUUID(), 2,
                        new ReceptionsHorsLigne.Saisie(Optional.of(BigDecimal.ONE), true, ReceptionsHorsLigne.Retour.AUCUN,
                                Optional.empty(), Optional.empty()))));
    }

    private static SynchroniserLotCommande.OperationSaisie compte() {
        return new SynchroniserLotCommande.OperationSaisie(new OperationId(UUID.randomUUID()), MAINTENANT,
                new SynchroniserLotCommande.CompteInventaire(new ComptesHorsLigne.Compte(UUID.randomUUID(), UUID.randomUUID(),
                        new ComptesHorsLigne.Quantite(Optional.of(BigDecimal.TEN), Optional.empty(), false), Optional.empty())));
    }
}
