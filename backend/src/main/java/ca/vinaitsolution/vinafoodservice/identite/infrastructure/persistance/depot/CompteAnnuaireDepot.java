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
    @Query("""
            select c.generation from CompteAnnuaireJpa c
            join UtilisateurJpa u on u.locataireId = c.locataireId and u.id = c.utilisateurId
            join ParametresAnnuaireJpa p on p.locataireId = c.locataireId
            where c.locataireId = :locataire and u.sujet = :sujet and u.estActif and p.estActif""")
    Optional<Integer> generationDuSujet(UUID locataire, String sujet);
}
