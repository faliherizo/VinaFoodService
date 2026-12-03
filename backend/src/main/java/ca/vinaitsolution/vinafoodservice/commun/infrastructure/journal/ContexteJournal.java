package ca.vinaitsolution.vinafoodservice.commun.infrastructure.journal;

import org.slf4j.MDC;

import java.util.Objects;
import java.util.Optional;

/**
 * Seul point d'accès au contexte du journal applicatif (MT-02 bis, normes §3.4) : chaque valeur est posée dans une portée
 * {@code try-with-resources} qui rétablit la valeur précédente à sa fermeture. Seuls des identifiants techniques y entrent (Loi 25).
 */
public final class ContexteJournal {

    public static final String CORRELATION = "correlation";
    public static final String LOCATAIRE = "locataire";
    public static final String UTILISATEUR = "utilisateur";
    public static final String OPERATION = "operation";

    private ContexteJournal() {
    }

    public static Portee correlation(String valeur) {
        return poser(CORRELATION, valeur);
    }

    public static Portee locataire(String valeur) {
        return poser(LOCATAIRE, valeur);
    }

    public static Portee utilisateur(String valeur) {
        return poser(UTILISATEUR, valeur);
    }

    /** Opération en cours : « module.tache » d'une tâche planifiée, nom du gestionnaire d'une commande. */
    public static Portee passage(String operation) {
        return poser(OPERATION, operation);
    }

    public static Optional<String> valeur(String cle) {
        return Optional.ofNullable(MDC.get(cle));
    }

    private static Portee poser(String cle, String valeur) {
        Portee portee = new Portee(cle, Optional.ofNullable(MDC.get(cle)));
        MDC.put(cle, Objects.requireNonNull(valeur, cle));
        return portee;
    }

    /** Portée d'une valeur : sa fermeture rétablit la valeur précédente, ou retire la clé. */
    public record Portee(String cle, Optional<String> precedente) implements AutoCloseable {

        @Override
        public void close() {
            precedente.ifPresentOrElse(valeur -> MDC.put(cle, valeur), () -> MDC.remove(cle));
        }
    }
}
