package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.MouvementJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Lectures JPQL du journal de l'inventaire (VF-64). */
public interface MouvementDepot extends Repository<MouvementJpa, MouvementJpa.Cle> {

    @Query("select min(m.survenuLe) from MouvementJpa m where m.locataireId = :locataire and m.siteId = :site")
    Optional<Instant> premierMouvement(@Param("locataire") UUID locataire, @Param("site") UUID site);
}
