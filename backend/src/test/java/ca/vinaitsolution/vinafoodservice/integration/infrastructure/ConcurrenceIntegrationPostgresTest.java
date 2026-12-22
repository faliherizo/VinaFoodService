package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.support.DeuxTransactions;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Files et ajouts idempotents de l'intégration sous concurrence réelle (VF-66) : deux instances ne réservent jamais la même ligne et
 * la seconde n'attend pas la première ; deux programmations d'un même envoi, ou deux réceptions d'un même avis, n'écrivent qu'une
 * ligne sans lever d'erreur, et la transaction de l'appelant reste utilisable après le doublon ignoré.
 */
class ConcurrenceIntegrationPostgresTest extends IntegrationPostgres {

    private static final Instant LE = EchangesFabrique.LE;
    private static final Duration BAIL = Duration.ofMinutes(5);
    /** Bien en deçà de l'attente d'un verrou : une seconde réservation qui attendrait la première échouerait ici. */
    private static final long SANS_ATTENTE_SECONDES = 10;

    @Autowired
    private EnvoiBonRepository envois;

    @Autowired
    private AvisLivraisonRepository avis;

    @Autowired
    private ConnecteurRepository connecteurs;

    @Autowired
    private EnvoiComptableRepository envoisComptables;

    @Autowired
    private ConnecteurComptableRepository connecteursComptables;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void doitSauterLesEnvoisDeBonsTenusParUneAutreInstanceSansLAttendre() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        envois.programmer(EchangesFabrique.envoi(locataire, EchangesFabrique.fournisseur(), UUID.randomUUID()));

        // Act
        List<List<EnvoiBon>> reservations = pendantLaPremiere(() -> envois.reserver(locataire, LE, BAIL, 10),
                () -> envois.reserver(locataire, LE, BAIL, 10));

        // Assert
        assertThat(reservations.get(0)).hasSize(1);
        assertThat(reservations.get(1)).isEmpty();
    }

    @Test
    void doitSauterLesEnvoisComptablesTenusParUneAutreInstanceSansLAttendre() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        envoisComptables.programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID()));
        envoisComptables.programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID()));

        // Act
        List<List<EnvoiComptable>> reservations = pendantLaPremiere(() -> envoisComptables.reserver(locataire, LE, BAIL, 1),
                () -> envoisComptables.reserver(locataire, LE, BAIL, 10));

        // Assert
        assertThat(reservations.get(0)).hasSize(1);
        assertThat(reservations.get(1)).hasSize(1).doesNotContainAnyElementsOf(reservations.get(0));
    }

    @Test
    void doitSauterLesTiragesTenusParUneAutreInstanceSansLAttendre() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        Connecteur du = planifie(locataire);
        connecteurs.enregistrer(du, VersionAgregat.INITIALE);

        // Act
        List<List<Connecteur>> reservations = pendantLaPremiere(() -> connecteurs.reserverTirages(locataire, LE, BAIL, 10),
                () -> connecteurs.reserverTirages(locataire, LE, BAIL, 10));

        // Assert
        assertThat(reservations).containsExactly(List.of(du), List.of());
    }

    @Test
    void doitSauterLeConnecteurComptableTenuParUneAutreInstanceSansLAttendre() {
        // Arrange
        ConnecteurComptable connecteur = ComptabiliteFabrique.connecteur(EchangesFabrique.locataire(), "sap-btp-odata",
                Set.of(CapaciteComptable.BUDGETS), true);
        connecteursComptables.enregistrer(connecteur, VersionAgregat.INITIALE);

        // Act
        List<List<TypeChargement>> reservations = pendantLaPremiere(
                () -> connecteursComptables.reserverChargements(connecteur.locataire(), LE, BAIL),
                () -> connecteursComptables.reserverChargements(connecteur.locataire(), LE, BAIL));

        // Assert
        assertThat(reservations).containsExactly(List.of(TypeChargement.BUDGETS), List.of());
    }

    @Test
    void doitNeProgrammerQuUnEnvoiDeBonPourDeuxProgrammationsSimultaneesDUneCommande() throws Exception {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        FournisseurId fournisseur = EchangesFabrique.fournisseur();
        UUID commande = UUID.randomUUID();
        boolean[] premiere = new boolean[1];

        // Act
        CompletableFuture<Boolean> seconde = DeuxTransactions.simultanees(transactions,
                () -> premiere[0] = envois.programmer(EchangesFabrique.envoi(locataire, fournisseur, commande)),
                () -> envois.programmer(EchangesFabrique.envoi(locataire, fournisseur, commande)));

        // Assert
        assertThat(List.of(premiere[0], seconde.get())).containsExactly(true, false);
        assertThat(lignes("integration.envoi_bon", locataire)).isOne();
    }

    @Test
    void doitNeProgrammerQuUnEnvoiComptablePourDeuxProgrammationsSimultaneesDUnFait() throws Exception {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        UUID fait = UUID.randomUUID();
        boolean[] premiere = new boolean[1];

        // Act
        CompletableFuture<Boolean> seconde = DeuxTransactions.simultanees(transactions,
                () -> premiere[0] = envoisComptables.programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, fait)),
                () -> envoisComptables.programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, fait)));

        // Assert
        assertThat(List.of(premiere[0], seconde.get())).containsExactly(true, false);
        assertThat(lignes("integration.envoi_comptable", locataire)).isOne();
    }

    @Test
    void doitNAjouterQuUnAvisPourDeuxReceptionsSimultaneesDuMemeNumero() throws Exception {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        FournisseurId fournisseur = EchangesFabrique.fournisseur();
        AvisLivraison premier = EchangesFabrique.avis(locataire, fournisseur, UUID.randomUUID(), EchangesFabrique.contenu("AV-1",
                EchangesFabrique.ligne("P-1", "2")));
        AvisLivraison second = EchangesFabrique.avis(locataire, fournisseur, UUID.randomUUID(), EchangesFabrique.contenu("AV-1",
                EchangesFabrique.ligne("P-2", "3")));
        boolean[] ajoute = new boolean[1];

        // Act
        CompletableFuture<Boolean> ensuite = DeuxTransactions.simultanees(transactions, () -> ajoute[0] = avis.ajouter(premier),
                () -> avis.ajouter(second));

        // Assert
        assertThat(List.of(ajoute[0], ensuite.get())).containsExactly(true, false);
        assertThat(proprietaire().sql("SELECT id FROM integration.avis_livraison WHERE locataire_id = :t")
                .param("t", locataire.valeur()).query(UUID.class).list()).containsExactly(premier.id().valeur());
    }

    @Test
    void doitLaisserLaTransactionDeLAppelantUtilisableApresUnDoublonIgnore() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        FournisseurId fournisseur = EchangesFabrique.fournisseur();
        UUID commande = UUID.randomUUID();
        UUID fait = UUID.randomUUID();
        AvisLivraison recu = EchangesFabrique.avis(locataire, fournisseur, UUID.randomUUID(), EchangesFabrique.contenu("AV-2",
                EchangesFabrique.ligne("P-1", "1")));
        envois.programmer(EchangesFabrique.envoi(locataire, fournisseur, commande));
        envoisComptables.programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, fait));
        avis.ajouter(recu);

        // Act
        List<Boolean> ecritures = transactions.execute(statut -> List.of(
                envois.programmer(EchangesFabrique.envoi(locataire, fournisseur, commande)),
                envoisComptables.programmer(ComptabiliteFabrique.envoi(locataire, TypeEnvoiComptable.ENGAGEMENT, fait)),
                avis.ajouter(EchangesFabrique.avis(locataire, fournisseur, UUID.randomUUID(), recu.contenu())),
                envois.programmer(EchangesFabrique.envoi(locataire, fournisseur, UUID.randomUUID()))));

        // Assert
        assertThat(ecritures).containsExactly(false, false, false, true);
        assertThat(lignes("integration.envoi_bon", locataire)).isEqualTo(2);
        assertThat(lignes("integration.envoi_comptable", locataire)).isOne();
        assertThat(lignes("integration.avis_livraison", locataire)).isOne();
    }

    /** Lignes du tenant relues par le propriétaire, hors des ports éprouvés. */
    private static long lignes(String table, LocataireId locataire) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :t").param("t", locataire.valeur())
                .query(Long.class).single();
    }

    /** La seconde réservation part d'un autre fil pendant que la première tient encore ses lignes, et doit rendre sans attendre. */
    private <T> List<T> pendantLaPremiere(Supplier<T> premiere, Supplier<T> seconde) {
        return transactions.execute(statut -> {
            T tenue = premiere.get();
            try {
                return List.of(tenue, CompletableFuture.supplyAsync(seconde).get(SANS_ATTENTE_SECONDES, TimeUnit.SECONDS));
            } catch (Exception exception) {
                throw new AssertionError("la seconde réservation a attendu la première ou a échoué", exception);
            }
        });
    }

    private static Connecteur planifie(LocataireId locataire) {
        Connecteur.Parametres parametres = new Connecteur.Parametres(new CodeProtocole("demonstration"), Optional.empty(),
                Optional.empty(), Set.of(Capacite.PRIX), new FrequenceTirage(24), true);
        return Connecteur.regler(locataire, EchangesFabrique.fournisseur(), new Connecteur.Reglage(parametres, HotesAutorises.AUCUN),
                EchangesFabrique.modification(0));
    }
}
