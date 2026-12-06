package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRejeteeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CorrespondanceEnConflit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.BilanChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeExterne;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Correspondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FraicheurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneRejetee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableCorrespondances;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat du connecteur financier, des correspondances, de la boîte d'envoi et du journal des chargements (VF-27), exécuté contre la
 * doublure et contre PostgreSQL (LSP) : version du réglage, réservation des chargements et envois dus, un envoi par fait et nature,
 * un code par objet, fraîcheur et quarantaine, lectures paginées et filtrées par tenant.
 */
public interface ComptabiliteRepositoryContrat {

    Instant LE = EchangesFabrique.LE;
    Duration BAIL = Duration.ofMinutes(5);

    ConnecteurComptableRepository connecteursComptables();

    CorrespondanceRepository correspondancesComptables();

    EnvoiComptableRepository envoisComptables();

    ChargementComptableRepository chargementsComptables();

    ConnecteurComptableLecture lectureComptable();

    private static Pagination premiere() {
        return new Pagination(1, 20);
    }

    private ConnecteurComptable regle(LocataireId locataire, Set<CapaciteComptable> capacites, boolean actif) {
        ConnecteurComptable connecteur = ComptabiliteFabrique.connecteur(locataire, "sap-btp-odata", capacites, actif);
        connecteursComptables().enregistrer(connecteur, VersionAgregat.INITIALE);
        return connecteur;
    }

    @Test
    default void doitRelireLeConnecteurRegle() {
        // Arrange
        ConnecteurComptable connecteur = regle(EchangesFabrique.locataire(), ComptabiliteFabrique.TOUTES, true);

        // Act
        Optional<ConnecteurComptable> relu = connecteursComptables().charger(connecteur.locataire());

        // Assert
        assertThat(relu).contains(connecteur);
    }

    @Test
    default void doitRefuserUnReglageSurUneVersionPerimee() {
        // Arrange
        ConnecteurComptable connecteur = regle(EchangesFabrique.locataire(), ComptabiliteFabrique.TOUTES, true);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> connecteursComptables().enregistrer(connecteur,
                VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUnReglageSurUnConnecteurAbsent() {
        // Arrange
        ConnecteurComptable connecteur = ComptabiliteFabrique.connecteur(EchangesFabrique.locataire(), "sap-btp-odata");

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> connecteursComptables().enregistrer(connecteur,
                new VersionAgregat(1)));
    }

    @Test
    default void doitRemplacerLeReglageSurLaVersionLue() {
        // Arrange
        ConnecteurComptable premier = regle(EchangesFabrique.locataire(), ComptabiliteFabrique.TOUTES, true);
        ConnecteurComptable second = ConnecteurComptable.regler(premier.locataire(), new ConnecteurComptable.Reglage(
                ComptabiliteFabrique.parametres("sap-btp-odata", Set.of(CapaciteComptable.BUDGETS), false), ComptabiliteFabrique.hotes()),
                EchangesFabrique.modification(1));

        // Act
        connecteursComptables().enregistrer(second, premier.revision().version());

        // Assert
        assertThat(connecteursComptables().charger(premier.locataire())).contains(second);
    }

    @Test
    default void doitTenirLaSanteDuConnecteur() {
        // Arrange
        ConnecteurComptable connecteur = regle(EchangesFabrique.locataire(), ComptabiliteFabrique.TOUTES, true);
        SanteConnecteur sante = SanteConnecteur.NEUVE.apresEchec(new SanteConnecteur.Echec(LE, "integration.echanges.reseau"),
                PolitiqueResilience.PAR_DEFAUT);

        // Act
        connecteursComptables().noterSante(connecteur.locataire(), sante);

        // Assert
        assertThat(connecteursComptables().sante(connecteur.locataire())).isEqualTo(sante);
    }

    @Test
    default void doitRendreUneSanteNeuveSansConnecteur() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        connecteursComptables().noterSante(locataire, SanteConnecteur.NEUVE.apresSucces(LE));

        // Act
        SanteConnecteur sante = connecteursComptables().sante(locataire);

        // Assert
        assertThat(sante).isEqualTo(SanteConnecteur.NEUVE);
    }

    @Test
    default void doitReserverLesChargementsEchusPuisLesRepousserDuBail() {
        // Arrange
        ConnecteurComptable connecteur = regle(EchangesFabrique.locataire(), Set.of(CapaciteComptable.BUDGETS, CapaciteComptable.FACTURES,
                CapaciteComptable.ENGAGEMENTS), true);
        List<TypeChargement> premiers = connecteursComptables().reserverChargements(connecteur.locataire(), LE, BAIL);

        // Act
        List<TypeChargement> seconds = connecteursComptables().reserverChargements(connecteur.locataire(), LE.plusSeconds(60), BAIL);

        // Assert
        assertThat(List.of(premiers, seconds)).containsExactly(List.of(TypeChargement.BUDGETS, TypeChargement.FACTURES), List.of());
    }

    @Test
    default void doitNeReserverQueLesChargementsDontLeProchainEstPasse() {
        // Arrange
        ConnecteurComptable connecteur = regle(EchangesFabrique.locataire(), ComptabiliteFabrique.TOUTES, true);
        connecteursComptables().programmerChargement(connecteur.locataire(), TypeChargement.BUDGETS, Optional.of(LE.plusSeconds(3600)));
        connecteursComptables().programmerChargement(connecteur.locataire(), TypeChargement.FACTURES, Optional.of(LE));
        connecteursComptables().programmerChargement(connecteur.locataire(), TypeChargement.PAIEMENTS, Optional.empty());

        // Act
        List<TypeChargement> dus = connecteursComptables().reserverChargements(connecteur.locataire(), LE, BAIL);

        // Assert
        assertThat(dus).containsExactly(TypeChargement.FACTURES, TypeChargement.PAIEMENTS);
    }

    @Test
    default void doitNeRienReserverPourUnConnecteurInactifOuAbsent() {
        // Arrange
        ConnecteurComptable inactif = regle(EchangesFabrique.locataire(), ComptabiliteFabrique.TOUTES, false);
        LocataireId sansConnecteur = EchangesFabrique.locataire();
        connecteursComptables().programmerChargement(sansConnecteur, TypeChargement.BUDGETS, Optional.of(LE));

        // Act
        List<List<TypeChargement>> dus = List.of(connecteursComptables().reserverChargements(inactif.locataire(), LE, BAIL),
                connecteursComptables().reserverChargements(sansConnecteur, LE, BAIL));

        // Assert
        assertThat(dus).containsExactly(List.of(), List.of());
    }

    @Test
    default void doitExposerLeReglageSansSecretEtLesProchainsChargements() {
        // Arrange
        ConnecteurComptable connecteur = regle(EchangesFabrique.locataire(), ComptabiliteFabrique.TOUTES, true);
        connecteursComptables().programmerChargement(connecteur.locataire(), TypeChargement.BUDGETS, Optional.of(LE));
        chargementsComptables().consigner(ComptabiliteFabrique.chargement(connecteur.locataire(), TypeChargement.BUDGETS, LE,
                Optional.empty()));

        // Act
        ConnecteurComptableVue vue = lectureComptable().connecteur(connecteur.locataire()).orElseThrow();

        // Assert
        assertThat(vue.reglage()).isEqualTo(new ConnecteurComptableVue.ReglageComptableVue("sap-btp-odata",
                Optional.of(ComptabiliteFabrique.ADRESSE), Optional.of(ComptabiliteFabrique.JETON), Optional.of(ComptabiliteFabrique.SECRET),
                List.of("BUDGETS", "DEMANDES", "ENGAGEMENTS", "FACTURES", "PAIEMENTS"), new ConnecteurComptableVue.CadencesVue(24, 168),
                true));
        assertThat(vue.prochains()).isEqualTo(new ConnecteurComptableVue.ProchainsChargementsVue(Optional.of(LE), Optional.empty(),
                Optional.empty()));
        assertThat(List.of(vue.fraicheur().connecteurActif(), vue.fraicheur().dernierChargement(), vue.version()))
                .containsExactly(true, Optional.of(LE), 1L);
    }

    @Test
    default void doitNeRienExposerSansConnecteur() {
        // Act
        Optional<ConnecteurComptableVue> vue = lectureComptable().connecteur(EchangesFabrique.locataire());

        // Assert
        assertThat(vue).isEmpty();
    }

    @Test
    default void doitDefinirRemplacerEtRetirerDesCorrespondances() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID site = UUID.randomUUID();
        UUID autre = UUID.randomUUID();
        correspondancesComptables().definir(locataire, new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC100"), site));
        correspondancesComptables().definir(locataire, new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC100"), autre));
        correspondancesComptables().definir(locataire, new Correspondance(TypeCorrespondance.FOURNISSEUR, new CodeExterne("F1"), site));
        boolean retire = correspondancesComptables().retirer(locataire, TypeCorrespondance.FOURNISSEUR, new CodeExterne("F1"));

        // Act
        TableCorrespondances table = correspondancesComptables().table(locataire);

        // Assert
        assertThat(List.of(retire, table.correspondances())).containsExactly(true, List.of(new Correspondance(
                TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC100"), autre)));
    }

    @Test
    default void doitRefuserUnSecondCodePourUnMemeObjet() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID site = UUID.randomUUID();
        correspondancesComptables().definir(locataire, new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC100"), site));
        Correspondance doublon = new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC200"), site);

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceEnConflit.class).isThrownBy(() -> correspondancesComptables().definir(locataire, doublon));
    }

    @Test
    default void doitRepondreFauxAuRetraitDUneCorrespondanceAbsente() {
        // Act
        boolean retire = correspondancesComptables().retirer(EchangesFabrique.locataire(), TypeCorrespondance.ARTICLE, new CodeExterne("X"));

        // Assert
        assertThat(retire).isFalse();
    }

    @Test
    default void doitListerLesCorrespondancesParNatureEtCode() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID site = UUID.randomUUID();
        correspondancesComptables().definir(locataire, new Correspondance(TypeCorrespondance.FOURNISSEUR, new CodeExterne("F2"),
                UUID.randomUUID()));
        correspondancesComptables().definir(locataire, new Correspondance(TypeCorrespondance.CENTRE_COUTS, new CodeExterne("CC9"), site));
        correspondancesComptables().definir(locataire, new Correspondance(TypeCorrespondance.FOURNISSEUR, new CodeExterne("F1"),
                UUID.randomUUID()));
        correspondancesComptables().definir(EchangesFabrique.locataire(), new Correspondance(TypeCorrespondance.FOURNISSEUR,
                new CodeExterne("F0"), UUID.randomUUID()));

        // Act
        List<Page<CorrespondanceVue>> pages = List.of(lectureComptable().correspondances(locataire, Optional.empty(), premiere()),
                lectureComptable().correspondances(locataire, Optional.of(TypeCorrespondance.CENTRE_COUTS), premiere()));

        // Assert
        assertThat(pages.getFirst().elements()).extracting(CorrespondanceVue::code).containsExactly("CC9", "F1", "F2");
        assertThat(pages.getLast().elements()).containsExactly(new CorrespondanceVue("CENTRE_COUTS", "CC9", site));
    }

    @Test
    default void doitProgrammerUnSeulEnvoiParFaitEtNature() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID fait = UUID.randomUUID();
        boolean premier = envoisComptables().programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, fait));
        boolean autreNature = envoisComptables().programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.DEMANDE_CREDIT, fait));

        // Act
        boolean second = envoisComptables().programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, fait));

        // Assert
        assertThat(List.of(premier, autreNature, second)).containsExactly(true, true, false);
    }

    @Test
    default void doitRelireUnEnvoiEtSonSuivi() {
        // Arrange
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(EchangesFabrique.locataire(), TypeEnvoiComptable.DEMANDE_CHARGE,
                UUID.randomUUID());
        envoisComptables().programmer(envoi);
        EnvoiComptable echoue = envoi.echouer("integration.echanges.reseau", LE, PolitiqueResilience.PAR_DEFAUT);
        envoisComptables().enregistrer(echoue);

        // Act
        Optional<EnvoiComptable> relu = envoisComptables().charger(envoi.locataire(), envoi.id());

        // Assert
        assertThat(relu).contains(echoue);
    }

    @Test
    default void doitReserverLesEnvoisDusDansLaLimiteEtLesRepousser() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        EnvoiComptable du = ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        EnvoiComptable envoye = ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        envoisComptables().programmer(du);
        envoisComptables().programmer(envoye);
        envoisComptables().enregistrer(envoye.reussir(LE));
        envoisComptables().programmer(ComptabiliteFabrique.envoi(EchangesFabrique.locataire(), TypeEnvoiComptable.ENGAGEMENT,
                UUID.randomUUID()));
        List<EnvoiComptable> reserves = envoisComptables().reserver(locataire, LE, BAIL, 10);

        // Act
        List<EnvoiComptable> encore = envoisComptables().reserver(locataire, LE.plusSeconds(60), BAIL, 10);

        // Assert
        assertThat(List.of(reserves, encore)).containsExactly(List.of(du.differer(LE.plus(BAIL))), List.of());
    }

    @Test
    default void doitListerLesEnvoisDuTenantParEtat() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        EnvoiComptable envoi = ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID());
        envoisComptables().programmer(envoi);
        envoisComptables().programmer(ComptabiliteFabrique.envoi(EchangesFabrique.locataire(), TypeEnvoiComptable.ENGAGEMENT,
                UUID.randomUUID()));

        // Act
        List<Page<EnvoiComptableVue>> pages = List.of(lectureComptable().envois(locataire, Optional.empty(), premiere()),
                lectureComptable().envois(locataire, Optional.of(EtatEnvoi.ENVOYE), premiere()));

        // Assert
        assertThat(pages.getFirst().elements()).extracting(EnvoiComptableVue::id, EnvoiComptableVue::type, EnvoiComptableVue::reference,
                vue -> vue.suivi().etat()).containsExactly(tuple(envoi.id().valeur(), "ENGAGEMENT", "C-2026-0042", "EN_ATTENTE"));
        assertThat(pages.getLast().total()).isZero();
    }

    @Test
    default void doitDonnerLaFraicheurEtLeDernierSuccesParDonnee() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        chargementsComptables().consigner(ComptabiliteFabrique.chargement(locataire, TypeChargement.BUDGETS, LE, Optional.empty()));
        chargementsComptables().consigner(ComptabiliteFabrique.chargement(locataire, TypeChargement.FACTURES, LE.plusSeconds(60),
                Optional.empty()));
        chargementsComptables().consigner(ComptabiliteFabrique.chargement(locataire, TypeChargement.BUDGETS, LE.plusSeconds(120),
                Optional.of("integration.echanges.reseau")));

        // Act
        FraicheurComptable fraicheur = chargementsComptables().fraicheur(locataire);

        // Assert
        assertThat(fraicheur).isEqualTo(new FraicheurComptable(Optional.of(LE.plusSeconds(60)), Optional.of(LE.plusSeconds(120))));
        assertThat(List.of(chargementsComptables().dernierSucces(locataire, TypeChargement.BUDGETS),
                chargementsComptables().dernierSucces(locataire, TypeChargement.PAIEMENTS)))
                .containsExactly(Optional.of(LE.minusSeconds(5)), Optional.empty());
    }

    @Test
    default void doitTenirLesLignesEnQuarantaineDUnChargement() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        BilanChargement bilan = BilanChargement.VIDE.importee().rejetee(new LigneRejetee(2, Optional.of("FAC-2"),
                "integration.comptable.correspondance-absente.fournisseur")).rejetee(new LigneRejetee(3, Optional.empty(), "motif.essai"));
        ChargementComptable chargement = ChargementComptable.reussi(new ChargementComptableId(UUID.randomUUID()), locataire,
                new ChargementComptable.Deroulement(TypeChargement.FACTURES, Declenchement.PLANIFIE, LE, LE.plusSeconds(3)), bilan);
        chargementsComptables().consigner(chargement);

        // Act
        Page<LigneRejeteeVue> rejets = lectureComptable().rejets(locataire, chargement.id(), premiere()).orElseThrow();

        // Assert
        assertThat(rejets.elements()).containsExactly(new LigneRejeteeVue(2, Optional.of("FAC-2"),
                "integration.comptable.correspondance-absente.fournisseur"), new LigneRejeteeVue(3, Optional.empty(), "motif.essai"));
        assertThat(lectureComptable().chargements(locataire, premiere()).elements()).extracting(ChargementComptableVue::type,
                ChargementComptableVue::declenchement, vue -> vue.compteurs().rejetees(), vue -> vue.compteurs().lues())
                .containsExactly(tuple("FACTURES", "PLANIFIE", 2, 3));
    }

    @Test
    default void doitTaireLesRejetsDUnChargementInconnuOuDUnAutreTenant() {
        // Arrange
        ChargementComptable chargement = ComptabiliteFabrique.chargement(EchangesFabrique.locataire(), TypeChargement.BUDGETS, LE,
                Optional.empty());
        chargementsComptables().consigner(chargement);

        // Act
        Optional<Page<LigneRejeteeVue>> rejets = lectureComptable().rejets(EchangesFabrique.locataire(), chargement.id(), premiere());

        // Assert
        assertThat(rejets).isEmpty();
    }
}
