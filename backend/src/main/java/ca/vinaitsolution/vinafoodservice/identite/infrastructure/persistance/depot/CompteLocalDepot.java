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
    @Query("""
            select c.generation from CompteLocalJpa c
            join UtilisateurJpa u on u.locataireId = c.locataireId and u.id = c.utilisateurId
            join ParametresConnexionLocaleJpa p on p.locataireId = c.locataireId
            where c.locataireId = :locataire and u.sujet = :sujet and u.estActif and p.estActive""")
    Optional<Integer> generationDuSujet(UUID locataire, String sujet);
}
