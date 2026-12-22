package ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Signal court diffusé à toutes les instances de l'API reliées à la même base (ADR 0194) : publié dans une transaction, il n'est
 * livré qu'à sa validation, jamais s'il est annulé ; publié hors transaction, il est livré aussitôt. Aucune file : un signal publié
 * pendant que l'écoute est coupée est perdu, et le récepteur en est prévenu à la reprise ({@link Recepteur#reprendre()}). Mécanisme
 * propre à chaque SGBD (ADR 0189) ; ne porte aucune donnée à croire, seulement de quoi désigner ce qu'il faut relire.
 */
public interface DiffusionEntreInstances {

    /** Longueur maximale d'un message, en octets UTF-8. */
    int OCTETS_MAX = 1_000;

    /** Nom de canal : minuscules, chiffres et soulignés, commençant par une lettre ; 63 caractères au plus. */
    Pattern CANAL = Pattern.compile("[a-z][a-z0-9_]{0,62}");

    /**
     * Publie le message aux récepteurs de ce canal sur toutes les instances, après la validation de la transaction en cours.
     *
     * @throws IllegalArgumentException canal mal formé, message vide ou de plus de {@value #OCTETS_MAX} octets
     */
    void publier(String canal, String message);

    /**
     * Inscrit le récepteur ; {@link Recepteur#reprendre()} est appelé dès que l'écoute du canal est effective, puis après chaque
     * rétablissement. Les messages sont livrés un à un, dans l'ordre de leur validation, sur le fil de l'écoute.
     *
     * @throws IllegalArgumentException canal mal formé
     */
    Ecoute ecouter(String canal, Recepteur recepteur);

    /** Ce que reçoit une instance. Une exception levée ici est journalisée (type seulement) et n'arrête pas l'écoute. */
    interface Recepteur {

        void recevoir(String message);

        /** L'écoute vient d'être établie ou rétablie : ce qui a été publié pendant la coupure est perdu. */
        void reprendre();
    }

    /** Inscription d'un récepteur ; fermée, plus rien ne lui est livré. */
    interface Ecoute extends AutoCloseable {

        @Override
        void close();
    }

    /** @throws IllegalArgumentException canal mal formé */
    static String canal(String canal) {
        if (canal == null || !CANAL.matcher(canal).matches()) {
            throw new IllegalArgumentException("canal de diffusion mal formé");
        }
        return canal;
    }

    /** @throws IllegalArgumentException message vide ou trop long */
    static String message(String message) {
        Objects.requireNonNull(message, "message");
        int octets = message.getBytes(StandardCharsets.UTF_8).length;
        if (octets == 0 || octets > OCTETS_MAX) {
            throw new IllegalArgumentException("message de diffusion de " + octets + " octets (1 à " + OCTETS_MAX + ")");
        }
        return message;
    }
}
