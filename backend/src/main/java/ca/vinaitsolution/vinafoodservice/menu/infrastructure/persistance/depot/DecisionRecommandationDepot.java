package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.DecisionRecommandationJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Décisions sur les recommandations, filtrées explicitement par tenant (ADR 0009, 0143). */
public interface DecisionRecommandationDepot extends Repository<DecisionRecommandationJpa, DecisionRecommandationJpa.Cle> {

    @Query("""
            select d from DecisionRecommandationJpa d where d.locataireId = :locataire and d.cycleId = :cycle
            order by d.verdict.decideLe desc, d.id asc""")
    Page<DecisionRecommandationJpa> duCycle(@Param("locataire") UUID locataire, @Param("cycle") UUID cycle, Pageable page);

    @Query("select d.cle from DecisionRecommandationJpa d where d.locataireId = :locataire and d.cycleId = :cycle")
    List<String> cles(@Param("locataire") UUID locataire, @Param("cycle") UUID cycle);

    @Query("""
            select d from DecisionRecommandationJpa d where d.locataireId = :locataire and d.proposee.surplusId in :surplus
            order by d.verdict.decideLe desc, d.id asc""")
    List<DecisionRecommandationJpa> desSurplus(@Param("locataire") UUID locataire, @Param("surplus") Collection<UUID> surplus);
}
