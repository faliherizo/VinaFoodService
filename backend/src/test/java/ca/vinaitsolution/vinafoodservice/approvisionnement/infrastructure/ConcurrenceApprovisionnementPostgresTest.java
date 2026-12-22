package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.support.DeuxTransactions.simultanees;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Garanties de l'approvisionnement sous concurrence (VF-71) : numéros de commande sans trou ni doublon, écritures des commandes, des
 * réceptions et des canaux sur la version lue — la seconde de deux écritures simultanées est refusée et nomme l'auteur de la première.
 */
class ConcurrenceApprovisionnementPostgresTest extends IntegrationPostgres {

    private static final int APPELS = 8;
    private static final int PAR_APPEL = 5;
    private static final long ATTENTE_MILLISECONDES = 500;
    private static final long DELAI_SECONDES = 60;
    private static final Acteur AUTRE = new Acteur("autre-chef");
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CommandeFabrique fabrique = new CommandeFabrique();

    @Autowired
    private NumerosCommandeRepository numeros;
    @Autowired
    private CommandeRepository commandes;
    @Autowired
    private ReceptionRepository receptions;
    @Autowired
    private CanalFournisseurRepository canaux;
    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitNumeroterSansTrouNiDoublonMalgreDesAppelsSimultanes() {
        // Arrange
        CountDownLatch depart = new CountDownLatch(1);

        // Act
        List<Integer> obtenus = reserverEnParallele(depart);

        // Assert
        assertThat(obtenus).containsExactlyInAnyOrderElementsOf(IntStream.rangeClosed(1, APPELS * PAR_APPEL).boxed().toList());
    }

    /** {@value #APPELS} fils libérés ensemble réservent chacun {@value #PAR_APPEL} numéros, chacun dans sa transaction. */
    private List<Integer> reserverEnParallele(CountDownLatch depart) {
        Callable<List<Integer>> appel = () -> {
            depart.await();
            return IntStream.range(0, PAR_APPEL).mapToObj(rang -> numeros.prochain(locataire, 2026)).toList();
        };
        try (ExecutorService executeur = Executors.newFixedThreadPool(APPELS)) {
            List<Future<List<Integer>>> enCours = IntStream.range(0, APPELS).mapToObj(rang -> executeur.submit(appel)).toList();
            depart.countDown();
            return enCours.stream().flatMap(resultat -> lire(resultat).stream()).toList();
        }
    }

    @Test
    void doitFaireAttendreLeSecondPremierNumeroDeLAnneeJusquALaValidationDuPremier() {
        // Act
        CompletableFuture<Integer> second = simultanees(transaction, () -> numeros.prochain(locataire, 2027),
                () -> numeros.prochain(locataire, 2027));

        // Assert
        assertThat(second.join()).isEqualTo(2);
        assertThat(compteur(2027)).isEqualTo(2);
    }

    @Test
    void doitRendreLePremierNumeroAuSecondQuandLaPremiereCreationEstAnnulee() {
        // Act
        CompletableFuture<Integer> second = secondePendantUnePremiereAnnulee(2030);

        // Assert
        assertThat(second.join()).isEqualTo(1);
        assertThat(compteur(2030)).isEqualTo(1);
    }

    @Test
    void doitFaireAttendreLeNumeroSuivantJusquALaValidationDuPrecedent() {
        // Arrange
        numeros.prochain(locataire, 2028);

        // Act
        CompletableFuture<Integer> second = simultanees(transaction, () -> numeros.prochain(locataire, 2028),
                () -> numeros.prochain(locataire, 2028));

        // Assert
        assertThat(second.join()).isEqualTo(3);
    }

    @Test
    void doitRendreLeRangDUneReservationAnnulee() {
        // Arrange
        numeros.prochain(locataire, 2029);

        // Act
        transaction.executeWithoutResult(statut -> {
            numeros.prochain(locataire, 2029);
            statut.setRollbackOnly();
        });

        // Assert
        assertThat(compteur(2029)).isEqualTo(1);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxSoumissionsSimultaneesDUneCommande() {
        // Arrange
        CommandeFournisseur commande = fabrique.commande(locataire);
        commandes.ajouter(commande);

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> soumettre(commande, CommandeFabrique.CHEF),
                () -> soumettre(commandes.charger(locataire, commande.id()).orElseThrow(), AUTRE));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class,
                        refus -> assertThat(refus.sujetAuteur()).contains(CommandeFabrique.CHEF.sujet()));
        assertThat(commandes.charger(locataire, commande.id()).orElseThrow().revision().auteur()).contains(CommandeFabrique.CHEF);
    }

    @Test
    void doitRefuserLeSecondDeDeuxConstatsSimultanesDUneReception() {
        // Arrange
        Reception reception = new ReceptionFabrique().commencer(envoyee());
        receptions.ajouter(reception);
        Reception copie = receptions.charger(locataire, reception.entete().origine().commande()).orElseThrow();

        // Act
        CompletableFuture<Void> second = simultanees(transaction, () -> constater(reception, "1", CommandeFabrique.CHEF),
                () -> constater(copie, "2", AUTRE));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(second::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class,
                        refus -> assertThat(refus.sujetAuteur()).contains(CommandeFabrique.CHEF.sujet()));
        Reception relue = receptions.charger(locataire, reception.entete().origine().commande()).orElseThrow();
        assertThat(relue.suivi().constats()).singleElement()
                .satisfies(constat -> assertThat(constat.constat().livree().valeur()).isEqualByComparingTo("1"));
        assertThat(relue.revision().version().numero()).isEqualTo(1);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxPremieresEcrituresDuCanalDUnFournisseur() {
        // Arrange
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> regler(fournisseur, CommandeFabrique.CHEF),
                () -> regler(fournisseur, AUTRE));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class,
                        refus -> assertThat(refus.sujetAuteur()).contains(CommandeFabrique.CHEF.sujet()));
    }

    private CommandeFournisseur envoyee() {
        CommandeFournisseur commande = fabrique.commande(locataire);
        commandes.ajouter(commande);
        commande.soumettre(new Modification(VersionAgregat.INITIALE, CommandeFabrique.CHEF, ReceptionFabrique.ENVOYEE));
        commandes.enregistrer(commande, VersionAgregat.INITIALE);
        commande.valider(new Modification(new VersionAgregat(1), CommandeFabrique.CONSEILLER, ReceptionFabrique.ENVOYEE));
        commandes.enregistrer(commande, new VersionAgregat(1));
        return commande;
    }

    private Void soumettre(CommandeFournisseur commande, Acteur par) {
        commande.soumettre(new Modification(VersionAgregat.INITIALE, par, LE));
        commandes.enregistrer(commande, VersionAgregat.INITIALE);
        return null;
    }

    private Void constater(Reception reception, String livree, Acteur par) {
        reception.constater(CommandeFabrique.POULET, ReceptionFabrique.conforme(livree),
                new Modification(VersionAgregat.INITIALE, par, ReceptionFabrique.RECUE));
        receptions.enregistrer(reception, VersionAgregat.INITIALE);
        return null;
    }

    private Void regler(FournisseurId fournisseur, Acteur par) {
        canaux.enregistrer(CanalFournisseur.regler(locataire, fournisseur, Optional.of(new AdresseCourriel("bons@fournisseur.example")),
                new Modification(VersionAgregat.INITIALE, par, LE)), VersionAgregat.INITIALE);
        return null;
    }

    /** Dernier rang validé du compteur, lu par le propriétaire (hors de l'adaptateur, sans réserver de numéro). */
    private int compteur(int annee) {
        return proprietaire().sql("SELECT dernier FROM approvisionnement.compteur_commande WHERE locataire_id = :locataire AND annee = :annee")
                .param("locataire", locataire.valeur()).param("annee", annee).query(Integer.class).single();
    }

    /** Première création de l'année tenue puis annulée pendant qu'une seconde attend ; rend l'issue de la seconde. */
    private CompletableFuture<Integer> secondePendantUnePremiereAnnulee(int annee) {
        return transaction.execute(statut -> {
            numeros.prochain(locataire, annee);
            CompletableFuture<Integer> seconde = CompletableFuture.supplyAsync(() -> numeros.prochain(locataire, annee));
            assertThatExceptionOfType(TimeoutException.class).isThrownBy(() -> seconde.get(ATTENTE_MILLISECONDES, TimeUnit.MILLISECONDS));
            statut.setRollbackOnly();
            return seconde;
        }).orTimeout(DELAI_SECONDES, TimeUnit.SECONDS);
    }

    private static List<Integer> lire(Future<List<Integer>> resultat) {
        try {
            return resultat.get();
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }
}
