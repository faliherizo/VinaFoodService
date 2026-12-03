package ca.vinaitsolution.vinafoodservice.incident.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;

import java.time.Instant;
import java.util.Optional;

/** Registre des événements de sécurité du tenant. */
public interface EvenementSecuriteRepository {

    void ajouter(EvenementSecurite evenement);

    Optional<EvenementSecurite> charger(LocataireId locataire, EvenementSecuriteId id);

    void mettreAJour(EvenementSecurite evenement);

    /** Vrai si un événement ouvert vise déjà cet acteur depuis l'instant donné (un seul par fenêtre, règle 1). */
    boolean existeOuvertPour(LocataireId locataire, String acteur, Instant depuis);
}
