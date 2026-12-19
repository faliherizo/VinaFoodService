package ca.vinaitsolution.vinafoodservice.synchronisation.application;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.PurgerJournalClesCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.RemplacerParametresSynchronisationCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.PurgerJournalClesGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.RemplacerParametresSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire.SynchroniserLotGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.LireParametresSynchronisationRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.LirePaquetSiteRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.LireParametresSynchronisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire.LirePaquetSiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantCongelationSurplus;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantInscriptionLot;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantOperation;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantProductionRepas;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantSortieCongelation;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.ExecutantSurplusRepas;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.SourcesPaquetSite;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.PaquetSiteVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ParametresSynchronisationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ResultatOperationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.StatutOperation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.OperationsSynchroniseesMemoire;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.OperationsSynchroniseesRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.ParametresSynchronisationMemoire;
import ca.vinaitsolution.vinafoodservice.synchronisation.doublure.RegistresSiteFixes;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Registres de la tablette sur doublures (VF-40 ; ADR 0168) : chaque type de saisie va à la commande publiée de son module, chaque
 * registre n'est joint aux données du site qu'à qui peut y écrire, la durée hors ligne se règle sur la version lue et le journal des
 * clés se purge au-delà de la fenêtre.
 */
class RegistresSynchronisationApplicationTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-19T12:00:00Z");
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 19);
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur CHEF = new Acteur("chef-nord");
    private static final UUID SITE = UUID.randomUUID();

    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final RegistresSiteFixes registres = new RegistresSiteFixes();
    private final OperationsSynchroniseesMemoire journal = new OperationsSynchroniseesMemoire();
    private Optional<DureeHorsLigne> duree = Optional.empty();

    private final UniteDeTravail unite = new UniteDeTravail() {
        @Override
        public <T> T executer(Supplier<T> travail) {
            return travail.get();
        }
    };

    private final SynchroniserLotGestionnaire gestionnaire = new SynchroniserLotGestionnaire(List.of(
            new ExecutantProductionRepas(registres), new ExecutantSurplusRepas(registres), new ExecutantCongelationSurplus(registres),
            new ExecutantSortieCongelation(registres), new ExecutantInscriptionLot(registres)),
            new SynchroniserLotGestionnaire.Depots(journal, locataire -> duree),
            new SynchroniserLotGestionnaire.Services(unite, horloge, (locataire, auteur) -> Optional.empty()));

    private final RepertoireInstallations installations = new RepertoireInstallations() {
        @Override
        public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
            return Optional.of(new InstallationVue(SITE, "CAMP", "Camp nord", new InstallationVue.Periode(LocalDate.of(2020, 1, 1),
                    Optional.empty()), true, Optional.empty(), new InstallationVue.Implantation(Optional.empty(), "America/Toronto",
                    OptionalInt.empty()), 0));
        }

        @Override
        public List<InstallationVue> installations(LocataireId locataire) {
            return List.of();
        }
    };

    @Test
    void doitConfierChaqueTypeDeSaisieALaCommandeDeSonModule() {
        // Arrange
        List<SynchroniserLotCommande.Charge> charges = List.of(production(), surplus(), congelation(), sortie(), lot());

        // Act
        List<ResultatOperationVue> resultats = gestionnaire.traiter(new SynchroniserLotCommande(LOCATAIRE, charges.stream()
                .map(charge -> new SynchroniserLotCommande.OperationSaisie(new OperationId(UUID.randomUUID()), MAINTENANT, charge))
                .toList(), CHEF));

        // Assert
        assertThat(resultats).extracting(ResultatOperationVue::statut).containsOnly(StatutOperation.APPLIQUEE);
        assertThat(resultats).allSatisfy(resultat -> assertThat(resultat.version()).isEmpty());
        assertThat(registres.recues).containsExactly(((SynchroniserLotCommande.ProductionRepas) charges.get(0)).production(),
                ((SynchroniserLotCommande.SurplusRepas) charges.get(1)).surplus(),
                ((SynchroniserLotCommande.CongelationSurplus) charges.get(2)).congelation(),
                ((SynchroniserLotCommande.SortieCongelation) charges.get(3)).sortie(),
                ((SynchroniserLotCommande.InscriptionLot) charges.get(4)).lot());
    }

    @Test
    void doitNommerLeTypeDeChaqueSaisieDesRegistres() {
        // Act
        List<TypeOperation> types = List.of(production(), surplus(), congelation(), sortie(), lot()).stream()
                .map(SynchroniserLotCommande.Charge::type).toList();

        // Assert
        assertThat(types).containsExactly(TypeOperation.PRODUCTION_REPAS, TypeOperation.SURPLUS_REPAS, TypeOperation.CONGELATION_SURPLUS,
                TypeOperation.SORTIE_CONGELATION, TypeOperation.INSCRIPTION_LOT);
    }

    @Test
    void doitRefuserALExecutantUneChargeDUnAutreType() {
        // Arrange
        List<ExecutantOperation> executants = List.of(new ExecutantProductionRepas(registres), new ExecutantSurplusRepas(registres),
                new ExecutantCongelationSurplus(registres), new ExecutantSortieCongelation(registres), new ExecutantInscriptionLot(registres));

        // Act
        List<Throwable> refus = executants.stream().map(executant -> catchThrowable(() -> executant.executer(LOCATAIRE,
                executant.type() == TypeOperation.INSCRIPTION_LOT ? production() : lot(), CHEF))).toList();

        // Assert
        assertThat(refus).hasSize(5).allSatisfy(erreur -> assertThat(erreur).isInstanceOf(IllegalArgumentException.class));
        assertThat(registres.recues).isEmpty();
    }

    @Test
    void doitJoindreTousLesRegistresAQuiPeutYEcrire() {
        // Act
        PaquetSiteVue.Registres lus = paquet(permission -> Optional.empty());

        // Assert
        assertThat(lus.lieux()).singleElement().satisfies(lieu -> assertThat(lieu.id()).isEqualTo(RegistresSiteFixes.LIEU));
        assertThat(lus.production()).hasValueSatisfying(journee -> assertThat(journee.jour()).isEqualTo(AUJOURDHUI));
        assertThat(lus.congelation()).isPresent();
        assertThat(lus.lots()).hasValueSatisfying(denrees -> assertThat(denrees).hasSize(1));
        assertThat(registres.joursLus).containsExactly(AUJOURDHUI);
    }

    @Test
    void doitNeJoindreQueLaJourneeEtLesLieuxAQuiEnregistreLaProduction() {
        // Act
        PaquetSiteVue.Registres lus = paquet(permission -> permission.equals(RegistresProductionHorsLigne.PERMISSION)
                || permission.equals("synchronisation.synchroniser") ? Optional.empty() : Optional.of(Set.of()));

        // Assert
        assertThat(lus.lieux()).hasSize(1);
        assertThat(lus.production()).isPresent();
        assertThat(lus.congelation()).isEmpty();
        assertThat(lus.lots()).isEmpty();
    }

    @Test
    void doitTaireLeRegistreDeCongelationAQuiNeLeLitPas() {
        // Act
        PaquetSiteVue.Registres lus = paquet(permission -> permission.equals(CongelationsHorsLigne.PERMISSION_LECTURE)
                || permission.equals(RegistresProductionHorsLigne.PERMISSION) ? Optional.of(Set.of()) : Optional.empty());

        // Assert
        assertThat(lus.lieux()).hasSize(1);
        assertThat(lus.production()).isEmpty();
        assertThat(lus.congelation()).isEmpty();
        assertThat(lus.lots()).isPresent();
    }

    @Test
    void doitNeJoindreAucunRegistreAQuiNeFaitQueSynchroniser() {
        // Act
        PaquetSiteVue.Registres lus = paquet(permission -> permission.equals("synchronisation.synchroniser") ? Optional.empty()
                : Optional.of(Set.of()));

        // Assert
        assertThat(lus).isEqualTo(PaquetSiteVue.Registres.AUCUN);
        assertThat(registres.joursLus).isEmpty();
    }

    @Test
    void doitLireLaDureeParDefautALaVersionZeroPuisLaDureeReglee() {
        // Arrange
        LireParametresSynchronisationGestionnaire lecture = new LireParametresSynchronisationGestionnaire(locataire -> Optional.empty());
        LireParametresSynchronisationGestionnaire reglee = new LireParametresSynchronisationGestionnaire(
                locataire -> Optional.of(new ParametresSynchronisationVue(24, 3)));

        // Act
        ParametresSynchronisationVue parDefaut = lecture.traiter(new LireParametresSynchronisationRequete(LOCATAIRE));

        // Assert
        assertThat(parDefaut).isEqualTo(new ParametresSynchronisationVue(72, 0));
        assertThat(reglee.traiter(new LireParametresSynchronisationRequete(LOCATAIRE))).isEqualTo(new ParametresSynchronisationVue(24, 3));
    }

    @Test
    void doitRemplacerLaDureeSurLaVersionLuePuisRefuserUneVersionDepassee() {
        // Arrange
        ParametresSynchronisationMemoire parametres = new ParametresSynchronisationMemoire();
        RemplacerParametresSynchronisationGestionnaire remplacement = new RemplacerParametresSynchronisationGestionnaire(parametres,
                horloge);

        // Act
        ParametresSynchronisationVue premiere = remplacement.traiter(new RemplacerParametresSynchronisationCommande(LOCATAIRE,
                VersionAgregat.INITIALE, 24, CHEF));

        // Assert
        assertThat(premiere).isEqualTo(new ParametresSynchronisationVue(24, 1));
        assertThat(parametres.charger(LOCATAIRE).orElseThrow().revision().le()).isEqualTo(MAINTENANT);
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> remplacement.traiter(
                new RemplacerParametresSynchronisationCommande(LOCATAIRE, VersionAgregat.INITIALE, 12, new Acteur("autre"))));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement.traiter(
                new RemplacerParametresSynchronisationCommande(LOCATAIRE, new VersionAgregat(1), 0, CHEF)));
        assertThat(parametres.charger(LOCATAIRE).orElseThrow().duree().heures()).isEqualTo(24);
    }

    @Test
    void doitPurgerLesClesAuDelaDeLaFenetreDuTenantDansLaBorne() {
        // Arrange
        duree = Optional.of(new DureeHorsLigne(2));
        OperationId ancienne = new OperationId(UUID.randomUUID());
        OperationId limite = new OperationId(UUID.randomUUID());
        journal.reserver(LOCATAIRE, OperationsSynchroniseesRepositoryContrat.recueLe(ancienne,
                MAINTENANT.minus(Duration.ofHours(2)).minus(Duration.ofMinutes(6))));
        journal.reserver(LOCATAIRE, OperationsSynchroniseesRepositoryContrat.recueLe(limite,
                MAINTENANT.minus(Duration.ofHours(2)).minus(Duration.ofMinutes(4))));
        PurgerJournalClesGestionnaire purge = new PurgerJournalClesGestionnaire(journal, locataire -> duree, horloge);

        // Act
        int purgees = purge.traiter(new PurgerJournalClesCommande(LOCATAIRE));

        // Assert
        assertThat(purgees).isEqualTo(1);
        assertThat(journal.reserver(LOCATAIRE, OperationsSynchroniseesRepositoryContrat.operation(ancienne))).isTrue();
        assertThat(journal.reserver(LOCATAIRE, OperationsSynchroniseesRepositoryContrat.operation(limite))).isFalse();
        assertThat(PurgerJournalClesGestionnaire.BORNE).isEqualTo(5_000);
    }

    @Test
    void doitPurgerAvecLaFenetreParDefautSansReglageDuTenant() {
        // Arrange
        OperationId cle = new OperationId(UUID.randomUUID());
        journal.reserver(LOCATAIRE, OperationsSynchroniseesRepositoryContrat.recueLe(cle, MAINTENANT.minus(Duration.ofHours(48))));
        PurgerJournalClesGestionnaire purge = new PurgerJournalClesGestionnaire(journal, locataire -> Optional.empty(), horloge);

        // Act
        int purgees = purge.traiter(new PurgerJournalClesCommande(LOCATAIRE));

        // Assert
        assertThat(purgees).isZero();
    }

    private PaquetSiteVue.Registres paquet(PorteeUtilisateur portee) {
        LirePaquetSiteGestionnaire lecteur = new LirePaquetSiteGestionnaire(new SourcesPaquetSite(installations,
                new ReceptionsVides(), locataire -> List.of(), new ComptesVides(), registres.sources()), portee, locataire -> duree,
                horloge);
        return lecteur.traiter(new LirePaquetSiteRequete(LOCATAIRE, SITE)).registres();
    }

    private static SynchroniserLotCommande.Charge production() {
        return new SynchroniserLotCommande.ProductionRepas(new RegistresProductionHorsLigne.Production(repas(), UUID.randomUUID(),
                new RegistresProductionHorsLigne.Portions(BigDecimal.TEN, Optional.of(BigDecimal.TEN), Optional.empty(), Optional.empty()),
                Optional.of(MAINTENANT)));
    }

    private static SynchroniserLotCommande.Charge surplus() {
        return new SynchroniserLotCommande.SurplusRepas(new RegistresProductionHorsLigne.Surplus(repas(), UUID.randomUUID(), BigDecimal.ONE,
                new RegistresProductionHorsLigne.Conservation(Optional.empty(), Optional.empty())));
    }

    private static SynchroniserLotCommande.Charge congelation() {
        return new SynchroniserLotCommande.CongelationSurplus(new CongelationsHorsLigne.Congelation(SITE, UUID.randomUUID(),
                Optional.of(BigDecimal.ONE), new CongelationsHorsLigne.Rangement(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty())));
    }

    private static SynchroniserLotCommande.Charge sortie() {
        return new SynchroniserLotCommande.SortieCongelation(new CongelationsHorsLigne.Sortie(UUID.randomUUID(), Optional.of(BigDecimal.ONE),
                Optional.empty()));
    }

    private static SynchroniserLotCommande.Charge lot() {
        return new SynchroniserLotCommande.InscriptionLot(new LotsHorsLigne.Lot(SITE, RegistresSiteFixes.DENREE, new LotsHorsLigne.Quantite(
                Optional.of(BigDecimal.ONE), Optional.empty()), new LotsHorsLigne.Caracteristiques(Optional.of(AUJOURDHUI.plusDays(5)),
                Optional.empty(), Optional.empty())));
    }

    private static RegistresProductionHorsLigne.Repas repas() {
        return new RegistresProductionHorsLigne.Repas(SITE, AUJOURDHUI, UUID.randomUUID());
    }

    /** Aucune réception en cours. */
    private static final class ReceptionsVides implements ReceptionsHorsLigne {

        @Override
        public List<ReceptionHorsLigneVue> enCours(LocataireId locataire,
                                                                                                                      String siteId) {
            return List.of();
        }

        @Override
        public long constater(LocataireId locataire, Constat constat, Acteur auteur) {
            throw new UnsupportedOperationException("Aucune réception à constater");
        }
    }

    /** Aucune prise en cours. */
    private static final class ComptesVides implements ComptesHorsLigne {

        @Override
        public Optional<PriseHorsLigneVue> priseEnCours(LocataireId locataire,
                                                                                                                    String siteId) {
            return Optional.empty();
        }

        @Override
        public void compter(LocataireId locataire, Compte compte, Acteur auteur) {
            throw new UnsupportedOperationException("Aucune prise à compter");
        }
    }
}
