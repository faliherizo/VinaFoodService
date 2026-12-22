package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ConstatReceptionJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Constats des réceptions du tenant (ADR 0130, 0189), en ajout seul : le rang le plus élevé de chaque denrée fait foi. */
public interface ConstatReceptionDepot extends Repository<ConstatReceptionJpa, ConstatReceptionJpa.Cle> {

    /** Dernier constat de chaque denrée de la réception, par denrée (l'ordre de {@code DISTINCT ON} remplacé). */
    @Query("""
            select k from ConstatReceptionJpa k
            where k.locataireId = :locataire and k.receptionId = :reception
              and k.rang = (select max(d.rang) from ConstatReceptionJpa d
                where d.locataireId = k.locataireId and d.receptionId = k.receptionId and d.denreeId = k.denreeId)
            order by k.denreeId""")
    List<ConstatReceptionJpa> derniers(@Param("locataire") UUID locataire, @Param("reception") UUID reception);

    /** Rang du dernier constat de la denrée, 0 s'il n'y en a aucun. */
    @Query("""
            select coalesce(max(k.rang), 0) from ConstatReceptionJpa k
            where k.locataireId = :locataire and k.receptionId = :reception and k.denreeId = :denree""")
    int rangMaximal(@Param("locataire") UUID locataire, @Param("reception") UUID reception, @Param("denree") UUID denree);
}
