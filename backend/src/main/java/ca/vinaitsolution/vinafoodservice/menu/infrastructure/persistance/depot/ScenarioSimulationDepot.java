package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ScenarioSimulationJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Scénarios de simulation, filtrés explicitement par tenant et par cycle (ADR 0009, 0151). */
public interface ScenarioSimulationDepot extends Repository<ScenarioSimulationJpa, ScenarioSimulationJpa.Cle> {

    @Query("""
            select s from ScenarioSimulationJpa s where s.locataireId = :locataire and s.cycleId = :cycle
            order by s.creeLe desc, s.id asc""")
    Page<ScenarioSimulationJpa> duCycle(@Param("locataire") UUID locataire, @Param("cycle") UUID cycle, Pageable page);

    @Query("select s from ScenarioSimulationJpa s where s.locataireId = :locataire and s.cycleId = :cycle and s.id = :id")
    Optional<ScenarioSimulationJpa> trouver(@Param("locataire") UUID locataire, @Param("cycle") UUID cycle, @Param("id") UUID id);

    @Query("select count(s) from ScenarioSimulationJpa s where s.locataireId = :locataire and s.cycleId = :cycle")
    long compter(@Param("locataire") UUID locataire, @Param("cycle") UUID cycle);
}
