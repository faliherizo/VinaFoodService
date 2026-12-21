package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.ParametresProductionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de production du tenant (une ligne au plus). */
public interface ParametresProductionDepot extends Repository<ParametresProductionJpa, UUID> {

    Optional<ParametresProductionJpa> findByLocataireId(UUID locataireId);

    /** Premier enregistrement des paramètres de production (version lue 0) : 0 ligne si une autre écriture l'a devancé (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresProductionJpa (locataireId, seuilEcart, dureeConservation, version, modifiePar, modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.reglage().seuilEcart()}, :#{#ligne.reglage().dureeConservation()},
              :#{#ligne.revision().version()}, :#{#ligne.revision().par()}, :#{#ligne.revision().le()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("ligne") ParametresProductionJpa ligne);

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresProductionJpa p set p.seuilEcart = :#{#ligne.reglage().seuilEcart()},
              p.dureeConservation = :#{#ligne.reglage().dureeConservation()}, p.version = :#{#ligne.revision().version()},
              p.modifiePar = :#{#ligne.revision().par()}, p.modifieLe = :#{#ligne.revision().le()}
            where p.locataireId = :#{#ligne.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("ligne") ParametresProductionJpa ligne, @Param("versionLue") long versionLue);
}
