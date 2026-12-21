package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa.ParametresSynchronisationJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de la synchronisation du tenant (une ligne au plus). */
public interface ParametresSynchronisationDepot extends Repository<ParametresSynchronisationJpa, UUID> {

    Optional<ParametresSynchronisationJpa> findByLocataireId(UUID locataireId);

    /** Premier enregistrement des paramètres de synchronisation (version lue 0) : 0 ligne si une autre écriture l'a devancé (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresSynchronisationJpa (locataireId, dureeHorsLigneHeures, version, modifiePar, modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.dureeHorsLigneHeures()}, :#{#ligne.revision().version()},
              :#{#ligne.revision().par()}, :#{#ligne.revision().le()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("ligne") ParametresSynchronisationJpa ligne);

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresSynchronisationJpa p set p.dureeHorsLigneHeures = :#{#ligne.dureeHorsLigneHeures()},
              p.version = :#{#ligne.revision().version()}, p.modifiePar = :#{#ligne.revision().par()},
              p.modifieLe = :#{#ligne.revision().le()}
            where p.locataireId = :#{#ligne.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("ligne") ParametresSynchronisationJpa ligne, @Param("versionLue") long versionLue);
}
