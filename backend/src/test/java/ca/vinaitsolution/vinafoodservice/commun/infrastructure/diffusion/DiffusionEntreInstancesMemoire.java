package ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Diffusion en mémoire (ADR 0194) : les instances d'un même {@link Support} se livrent les messages sur le fil de l'émettrice, à la
 * validation de la transaction en cours s'il y en a une ; l'écoute est effective dès l'inscription. {@link #retablir()} simule le
 * rétablissement d'une écoute coupée.
 */
public final class DiffusionEntreInstancesMemoire implements DiffusionEntreInstances {

    /** Ce que partagent les instances (la base, en production). */
    public static final class Support {

        private final List<DiffusionEntreInstancesMemoire> instances = new CopyOnWriteArrayList<>();
    }

    /** Messages publiés par cette instance, dans l'ordre. */
    public final List<String> publies = new CopyOnWriteArrayList<>();
    private final Support support;
    private final Map<String, List<Recepteur>> recepteurs = new ConcurrentHashMap<>();

    public DiffusionEntreInstancesMemoire() {
        this(new Support());
    }

    public DiffusionEntreInstancesMemoire(Support support) {
        this.support = support;
        support.instances.add(this);
    }

    @Override
    public void publier(String canal, String message) {
        String nom = DiffusionEntreInstances.canal(canal);
        String contenu = DiffusionEntreInstances.message(message);
        Runnable livraison = () -> {
            publies.add(contenu);
            support.instances.forEach(instance -> instance.livrer(nom, contenu));
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    livraison.run();
                }
            });
        } else {
            livraison.run();
        }
    }

    @Override
    public Ecoute ecouter(String canal, Recepteur recepteur) {
        String nom = DiffusionEntreInstances.canal(canal);
        recepteurs.computeIfAbsent(nom, cle -> new CopyOnWriteArrayList<>()).add(recepteur);
        recepteur.reprendre();
        return () -> recepteurs.getOrDefault(nom, List.of()).remove(recepteur);
    }

    /** L'écoute vient d'être rétablie : chaque récepteur en est prévenu. */
    public void retablir() {
        recepteurs.values().forEach(liste -> liste.forEach(Recepteur::reprendre));
    }

    private void livrer(String canal, String message) {
        recepteurs.getOrDefault(canal, List.of()).forEach(recepteur -> {
            try {
                recepteur.recevoir(message);
            } catch (RuntimeException echec) {
                // Comme l'adaptateur : un récepteur en échec n'empêche pas les autres.
            }
        });
    }
}
