package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CommentaireCelluleJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Commentaires par cellule du dernier retour d'un cycle (VF-90), filtrés explicitement par tenant (ADR 0009). */
public interface CommentaireCelluleDepot extends Repository<CommentaireCelluleJpa, CommentaireCelluleJpa.Cle> {

    /** Au plus 100 (borne du retour), par jour puis par type de repas. */
    List<CommentaireCelluleJpa> findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(UUID locataireId, UUID cycleId);

    /** Retire les commentaires du cycle avant d'écrire ceux de sa validation courante ; la session est vidée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from CommentaireCelluleJpa c where c.locataireId = :locataire and c.cycleId = :cycle")
    void supprimer(@Param("locataire") UUID locataire, @Param("cycle") UUID cycle);
}
