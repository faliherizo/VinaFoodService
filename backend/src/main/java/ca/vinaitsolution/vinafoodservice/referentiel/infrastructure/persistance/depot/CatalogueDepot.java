package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Catalogues du tenant (ADR 0189) : chaque requête porte le tenant ; la RLS reste le second rideau. */
public interface CatalogueDepot extends Repository<CatalogueJpa, CatalogueJpa.Cle> {

    Optional<CatalogueJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /**
     * Écriture conditionnelle (verrou optimiste, ADR 0040) des seules colonnes permises au rôle applicatif (libellés, révision) :
     * 0 ligne si une autre écriture a changé la version lue.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CatalogueJpa c set c.libelles = :#{#catalogue.libelles()}, c.version = :#{#catalogue.revision().version()},
              c.modifiePar = :#{#catalogue.revision().par()}, c.modifieLe = :#{#catalogue.revision().le()}
            where c.locataireId = :#{#catalogue.cle().locataireId()} and c.id = :#{#catalogue.cle().id()} and c.version = :versionLue""")
    int mettreAJour(@Param("catalogue") CatalogueJpa catalogue, @Param("versionLue") long versionLue);
}
