package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Un chargement qui tient le verrou d'un couple sur un fil dédié, jusqu'à {@link #terminer} (ou au plus {@value #DELAI_SECONDES} s).
 * Ses propres fils, fermés par {@link #terminer}, rendent les essais concurrents indépendants du pool commun.
 */
public final class Occupation {

    public static final long DELAI_SECONDES = 10;

    private final ExecutorService fils = Executors.newFixedThreadPool(2);
    private final CountDownLatch liberation = new CountDownLatch(1);
    private final Future<Boolean> detenteur;

    private Occupation(SerialisationChargements verrou, LocataireId locataire, FournisseurId fournisseur, Runnable sousLeVerrou) {
        CountDownLatch entree = new CountDownLatch(1);
        detenteur = fils.submit(() -> verrou.sousVerrou(locataire, fournisseur, () -> {
            sousLeVerrou.run();
            entree.countDown();
            return attendre(liberation);
        }));
        if (!attendre(entree)) {
            throw new IllegalStateException("le premier chargement n'a pas pris le verrou");
        }
    }

    /** Prend le verrou du couple et le garde ; rend la main une fois le verrou tenu. */
    public static Occupation prendre(SerialisationChargements verrou, LocataireId locataire, FournisseurId fournisseur) {
        return new Occupation(verrou, locataire, fournisseur, () -> { });
    }

    /** Prend le verrou du couple, exécute l'action sous le verrou, puis le garde. */
    public static Occupation prendre(SerialisationChargements verrou, LocataireId locataire, FournisseurId fournisseur,
                                     Runnable sousLeVerrou) {
        return new Occupation(verrou, locataire, fournisseur, sousLeVerrou);
    }

    /** Lance un autre traitement sur un fil de l'occupation. */
    public <T> CompletableFuture<T> lancer(Supplier<T> traitement) {
        return CompletableFuture.supplyAsync(traitement, fils);
    }

    /** Libère le verrou et rend vrai si le chargement qui le tenait s'est terminé normalement. */
    public boolean terminer() {
        liberation.countDown();
        try {
            return detenteur.get(DELAI_SECONDES, TimeUnit.SECONDS);
        } catch (Exception echec) {
            return false;
        } finally {
            fils.shutdown();
        }
    }

    private static boolean attendre(CountDownLatch signal) {
        try {
            return signal.await(DELAI_SECONDES, TimeUnit.SECONDS);
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
