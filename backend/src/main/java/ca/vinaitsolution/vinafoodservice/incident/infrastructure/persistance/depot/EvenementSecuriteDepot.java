package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa.EvenementSecuriteJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface EvenementSecuriteDepot extends JpaRepository<EvenementSecuriteJpa, EvenementSecuriteJpa.Cle> {

    @Query("SELECT e FROM EvenementSecuriteJpa e WHERE e.locataireId = :locataire ORDER BY e.signaleLe DESC, e.id")
    Page<EvenementSecuriteJpa> recents(@Param("locataire") UUID locataire, Pageable page);

    @Query("SELECT count(e) > 0 FROM EvenementSecuriteJpa e WHERE e.locataireId = :locataire AND e.acteurEnCause = :acteur "
            + "AND e.nature = :nature AND e.closLe IS NULL AND e.signaleLe >= :depuis")
    boolean existeOuvert(@Param("locataire") UUID locataire, @Param("acteur") String acteur, @Param("nature") String nature,
                         @Param("depuis") Instant depuis);
}
