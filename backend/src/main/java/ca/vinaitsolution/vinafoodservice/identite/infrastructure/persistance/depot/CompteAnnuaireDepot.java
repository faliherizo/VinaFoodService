package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CompteAnnuaireJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Comptes d'annuaire du tenant (ADR 0045). */
public interface CompteAnnuaireDepot extends Repository<CompteAnnuaireJpa, UUID> {

    Optional<CompteAnnuaireJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /** SELECT … FOR UPDATE : le verrou tient jusqu'à la fin de la transaction appelante. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CompteAnnuaireJpa> findVerrouilleByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /**
     * Génération en vigueur du compte d'annuaire de ce sujet (révocation des sessions, ADR 0045) : seulement pour un utilisateur actif
     * d'un tenant dont l'annuaire est actif ; sinon rien, et la session est refusée.
     */
    @Query(value = "SELECT c.generation FROM identite.compte_annuaire c JOIN identite.utilisateur u "
            + "ON u.locataire_id = c.locataire_id AND u.id = c.utilisateur_id JOIN identite.parametres_annuaire p "
            + "ON p.locataire_id = c.locataire_id WHERE c.locataire_id = :locataire AND u.sujet = :sujet AND u.est_actif "
            + "AND p.est_actif", nativeQuery = true)
    Optional<Integer> generationDuSujet(UUID locataire, String sujet);
}
