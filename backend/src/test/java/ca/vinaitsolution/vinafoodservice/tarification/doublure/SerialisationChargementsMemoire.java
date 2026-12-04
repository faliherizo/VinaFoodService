package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Doublure du verrou des chargements : un sémaphore d'un jeton par couple (non réentrant, comme le verrou de transaction de
 * PostgreSQL vu d'une autre requête). Retient les couples demandés ; {@link #occuper} simule un chargement en cours.
 */
public class SerialisationChargementsMemoire implements SerialisationChargements {

    private final Map<String, Semaphore> verrous = new ConcurrentHashMap<>();
    private final List<String> demandes = new CopyOnWriteArrayList<>();
    private final Duration attente;

    public SerialisationChargementsMemoire() {
        this(Duration.ofSeconds(15));
    }

    public SerialisationChargementsMemoire(Duration attente) {
        if (attente.toMillis() < 1) {
            throw new IllegalArgumentException("l'attente du verrou des chargements doit valoir au moins 1 ms");
        }
        this.attente = attente;
    }

    @Override
    public <T> T sousVerrou(LocataireId locataire, FournisseurId fournisseur, Supplier<T> traitement) {
        String couple = couple(locataire, fournisseur);
        demandes.add(couple);
        Semaphore verrou = verrou(couple);
        acquerir(verrou);
        try {
            return traitement.get();
        } finally {
            verrou.release();
        }
    }

    /** Prend le verrou du couple sans le rendre : le prochain chargement de ce couple attend, puis échoue. */
    public void occuper(LocataireId locataire, FournisseurId fournisseur) {
        acquerir(verrou(couple(locataire, fournisseur)));
    }

    /** Vrai si un traitement tient en ce moment le verrou du couple. */
    public boolean estTenu(LocataireId locataire, FournisseurId fournisseur) {
        return verrou(couple(locataire, fournisseur)).availablePermits() == 0;
    }

    /** Couples « tenant:fournisseur » demandés, dans l'ordre. */
    public List<String> demandes() {
        return List.copyOf(demandes);
    }

    public static String couple(LocataireId locataire, FournisseurId fournisseur) {
        return locataire.valeur() + ":" + fournisseur.valeur();
    }

    private Semaphore verrou(String couple) {
        return verrous.computeIfAbsent(couple, cle -> new Semaphore(1));
    }

    private void acquerir(Semaphore verrou) {
        try {
            if (!verrou.tryAcquire(attente.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new ChargementEnCours();
            }
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
            throw new ChargementEnCours();
        }
    }
}
