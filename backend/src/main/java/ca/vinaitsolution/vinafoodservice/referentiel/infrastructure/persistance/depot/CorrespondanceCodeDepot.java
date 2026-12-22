package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CorrespondanceCodeJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Correspondances de codes du tenant (ADR 0189). */
public interface CorrespondanceCodeDepot extends Repository<CorrespondanceCodeJpa, CatalogueJpa.Cle> {

    Optional<CorrespondanceCodeJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Ne ferme qu'une correspondance encore ouverte : 0 ligne signifie qu'un autre administrateur l'a déjà remplacée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CorrespondanceCodeJpa c set c.effetAu = :effetAu
            where c.locataireId = :#{#cle.locataireId()} and c.id = :#{#cle.id()} and c.effetAu is null""")
    int fermer(@Param("cle") CatalogueJpa.Cle cle, @Param("effetAu") LocalDate effetAu);
}
