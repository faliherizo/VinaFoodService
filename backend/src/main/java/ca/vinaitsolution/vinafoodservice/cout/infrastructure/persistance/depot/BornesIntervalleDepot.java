package ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.jpa.BornesIntervalleJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Bornes d'intervalle du tenant (ADR 0009), filtrées explicitement par tenant. */
public interface BornesIntervalleDepot extends Repository<BornesIntervalleJpa, BornesIntervalleJpa.Cle> {

    Optional<BornesIntervalleJpa> findByLocataireIdAndTypePlatId(UUID locataireId, UUID typePlatId);

    /** Une ligne par type de plat borné : bornée par le catalogue des types de plat du tenant. */
    List<BornesIntervalleJpa> findByLocataireId(UUID locataireId);

    /** Premières bornes d'un type de plat (version lue 0) : 0 ligne si une autre écriture les a devancées (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into BornesIntervalleJpa (locataireId, typePlatId, borneBasse, borneHaute, version, modifiePar, modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.typePlatId()}, :#{#ligne.borneBasse()}, :#{#ligne.borneHaute()},
              :#{#ligne.version()}, :#{#ligne.modifiePar()}, :#{#ligne.modifieLe()})
            on conflict (locataireId, typePlatId) do nothing""")
    int inserer(@Param("ligne") BornesIntervalleJpa ligne);

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update BornesIntervalleJpa b set b.borneBasse = :#{#ligne.borneBasse()}, b.borneHaute = :#{#ligne.borneHaute()},
              b.version = :#{#ligne.version()}, b.modifiePar = :#{#ligne.modifiePar()}, b.modifieLe = :#{#ligne.modifieLe()}
            where b.locataireId = :#{#ligne.locataireId()} and b.typePlatId = :#{#ligne.typePlatId()} and b.version = :versionLue""")
    int mettreAJour(@Param("ligne") BornesIntervalleJpa ligne, @Param("versionLue") long versionLue);
}
