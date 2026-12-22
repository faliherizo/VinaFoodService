package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ParametresInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static ca.vinaitsolution.vinafoodservice.support.DeuxTransactions.simultanees;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Garanties de l'inventaire sous concurrence (VF-72), jouées avant et après la réécriture en HQL : paramètres écrits sur la version
 * lue — la seconde de deux écritures simultanées, d'un autre acteur, est refusée et nomme l'auteur de la première —, une seule prise
 * en cours par site, une prise terminée une seule fois.
 */
class ConcurrenceInventairePostgresTest extends IntegrationPostgres {

    private static final Acteur PREMIER = new Acteur("premier-chef");
    private static final Acteur AUTRE = new Acteur("autre-chef");
    private static final Instant LE = InventaireFabrique.LE;

    private final LocataireId locataire = InventaireFabrique.locataire();
    private final SiteId site = InventaireFabrique.site();

    @Autowired
    private ParametresInventaireRepository parametres;
    @Autowired
    private PriseInventaireRepository prises;
    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitRefuserLeSecondDeDeuxPremiersReglagesSimultanesEnNommantLAuteurDuPremier() {
        // Arrange
        ParametresInventaire duPremier = regles(ParametresInventaire.parDefaut(locataire), 15, PREMIER);
        ParametresInventaire deLAutre = regles(ParametresInventaire.parDefaut(locataire), 30, AUTRE);

        // Act
        CompletableFuture<Void> second = simultanees(transaction, () -> parametres.enregistrer(duPremier, VersionAgregat.INITIALE),
                () -> {
                    parametres.enregistrer(deLAutre, VersionAgregat.INITIALE);
                    return null;
                });

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(second::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIER.sujet()));
        assertThat(seuilEnregistre()).isEqualTo(15);
    }

    @Test
    void doitRefuserLeSecondDeDeuxReglagesSimultanesSurLaMemeVersionEnNommantLAuteurDuPremier() {
        // Arrange
        ParametresInventaire initiaux = regles(ParametresInventaire.parDefaut(locataire), 10, InventaireFabrique.CHEF);
        parametres.enregistrer(initiaux, VersionAgregat.INITIALE);
        ParametresInventaire lus = parametres.charger(locataire);
        ParametresInventaire duPremier = regles(lus, 15, PREMIER);
        ParametresInventaire deLAutre = regles(lus, 30, AUTRE);

        // Act
        CompletableFuture<Void> second = simultanees(transaction, () -> parametres.enregistrer(duPremier, lus.revision().version()),
                () -> {
                    parametres.enregistrer(deLAutre, lus.revision().version());
                    return null;
                });

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(second::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIER.sujet()));
        assertThat(seuilEnregistre()).isEqualTo(15);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxPrisesCommenceesEnMemeTempsSurLeMemeSite() {
        // Arrange
        PriseInventaire premiere = InventaireFabrique.prise(locataire, site, List.of(InventaireFabrique.denree()));
        PriseInventaire seconde = InventaireFabrique.prise(locataire, site, List.of(InventaireFabrique.denree()));

        // Act
        CompletableFuture<Void> refus = simultanees(transaction, () -> prises.ajouter(premiere), () -> {
            prises.ajouter(seconde);
            return null;
        });

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(refus::join).havingCause().isInstanceOf(PriseDejaEnCours.class);
        assertThat(prisesEnregistrees()).isOne();
    }

    @Test
    void doitRefuserLaSecondeDeDeuxTerminaisonsSimultaneesDUnePrise() {
        // Arrange
        DenreeId farine = InventaireFabrique.denree();
        PriseInventaire prise = InventaireFabrique.prise(locataire, site, List.of(farine));
        prises.ajouter(prise);
        PriseInventaire comptee = prise.compter(farine, new Ecart(new BigDecimal("2"), new BigDecimal("2")), SeuilEcart.PAR_DEFAUT,
                InventaireFabrique.comptage("2", true));
        prises.enregistrerLigne(comptee, farine);
        PriseInventaire finieParLePremier = comptee.terminer(LE);
        PriseInventaire finieParLAutre = comptee.terminer(LE.plusSeconds(60));

        // Act
        CompletableFuture<Void> seconde = simultanees(transaction, () -> prises.enregistrerTerminaison(finieParLePremier), () -> {
            prises.enregistrerTerminaison(finieParLAutre);
            return null;
        });

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause().isInstanceOf(PriseTerminee.class);
        assertThat(termineeLe()).isEqualTo(LE);
    }

    private static ParametresInventaire regles(ParametresInventaire lus, int seuil, Acteur auteur) {
        return lus.remplacer(new SeuilEcart(seuil), false, new Modification(lus.revision().version(), auteur, LE));
    }

    private int seuilEnregistre() {
        return proprietaire().sql("SELECT seuil_ecart FROM inventaire.parametres WHERE locataire_id = ?").param(locataire.valeur())
                .query(Integer.class).single();
    }

    private long prisesEnregistrees() {
        return proprietaire().sql("SELECT count(*) FROM inventaire.prise WHERE locataire_id = ? AND site_id = ?")
                .param(locataire.valeur()).param(site.valeur()).query(Long.class).single();
    }

    private Instant termineeLe() {
        return proprietaire().sql("SELECT terminee_le FROM inventaire.prise WHERE locataire_id = ?").param(locataire.valeur())
                .query(Timestamp.class).single().toInstant();
    }
}
