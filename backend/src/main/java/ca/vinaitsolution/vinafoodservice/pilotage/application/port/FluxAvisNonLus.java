package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Optional;

/**
 * Flux du nombre de mes avis d'alertes non lus, poussé à chaque avis émis ou lu (VF-77, ADR 0194). Le nombre est recompté par
 * l'instance qui tient le flux ; le flux se termine à sa fin, ou plus tôt si le tenant n'est plus actif.
 */
public interface FluxAvisNonLus {

    /**
     * Ouvre un flux et envoie aussitôt le nombre courant.
     *
     * @return vide si la personne, ou l'instance, tient déjà le nombre maximal de flux
     */
    Optional<Abonnement> ouvrir(LocataireId locataire, String destinataire, Instant fin, Recepteur recepteur);

    /** Ce que reçoit la personne. Une exception levée ici ferme le flux. */
    interface Recepteur {

        void nonLus(long nombre);

        /** Signe de vie, sans donnée. */
        void battement();

        /** Le flux est fermé par le serveur (fin atteinte, tenant inactif). */
        void terminer();
    }

    /** Flux ouvert ; le fermer libère sa place (la personne s'est déconnectée). */
    interface Abonnement {

        Instant fin();

        void fermer();
    }
}
