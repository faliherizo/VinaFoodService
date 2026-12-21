package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RepasCycleJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Repas composés d'un cycle, filtrés explicitement par tenant (ADR 0009). */
public interface RepasCycleDepot extends Repository<RepasCycleJpa, RepasCycleJpa.Cle> {

    /** Au plus 120 jours × les types de repas désignés du tenant. */
    List<RepasCycleJpa> findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(UUID locataireId, UUID cycleId);

    /**
     * Repas remplacé : sa ligne est supprimée avant l'insertion des nouveaux choix. La session est vidée : elle peut tenir cette ligne,
     * et refuserait d'en insérer une autre de même clé.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from RepasCycleJpa r where r.locataireId = :#{#repas.locataireId()} and r.cycleId = :#{#repas.cycleId()}
              and r.jour = :#{#repas.jour()} and r.typeRepasId = :#{#repas.typeRepasId()}""")
    void supprimer(@Param("repas") RepasCycleJpa.Cle repas);
}
