package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CompteLocalJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface CompteLocalDepot extends JpaRepository<CompteLocalJpa, UUID> {

    Optional<CompteLocalJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /** SELECT … FOR UPDATE : le verrou tient jusqu'à la fin de la transaction appelante. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CompteLocalJpa> findVerrouilleByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /**
     * Génération en vigueur du compte local de ce sujet (révocation des sessions, ADR 0039) : seulement pour un utilisateur actif d'un
     * tenant dont la connexion locale est active ; sinon rien, et la session est refusée.
     */
    @Query(value = "SELECT c.generation FROM identite.compte_local c JOIN identite.utilisateur u "
            + "ON u.locataire_id = c.locataire_id AND u.id = c.utilisateur_id JOIN identite.parametres_connexion_locale p "
            + "ON p.locataire_id = c.locataire_id WHERE c.locataire_id = :locataire AND u.sujet = :sujet AND u.est_actif "
            + "AND p.est_active", nativeQuery = true)
    Optional<Integer> generationDuSujet(UUID locataire, String sujet);
}
