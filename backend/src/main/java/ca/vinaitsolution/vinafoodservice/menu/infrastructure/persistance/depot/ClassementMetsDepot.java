package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ClassementMetsJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Classements des mets du tenant, filtrés explicitement par tenant (ADR 0009) ; écrits sur la version lue (ADR 0040). */
public interface ClassementMetsDepot extends Repository<ClassementMetsJpa, ClassementMetsJpa.Cle> {

    Optional<ClassementMetsJpa> findByLocataireIdAndRecetteId(UUID locataireId, UUID recetteId);

    /** Au plus les mets demandés (≤ 500). */
    List<ClassementMetsJpa> findByLocataireIdAndRecetteIdIn(UUID locataireId, Collection<UUID> recettes);

    /** Premier classement d'un mets : 0 ligne si une écriture concurrente l'a déjà inséré. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ClassementMetsJpa (locataireId, recetteId, familles, version, modifiePar, modifieLe)
            values (:#{#classement.locataireId()}, :#{#classement.recetteId()}, :#{#classement.colonneFamilles()}, :#{#classement.version()},
              :#{#classement.modifiePar()}, :#{#classement.modifieLe()})
            on conflict (locataireId, recetteId) do nothing""")
    int inserer(@Param("classement") ClassementMetsJpa classement);

    /** 0 ligne si une autre écriture a dépassé la version lue. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ClassementMetsJpa c set c.familles = :#{#classement.colonneFamilles()}, c.version = :#{#classement.version()},
              c.modifiePar = :#{#classement.modifiePar()}, c.modifieLe = :#{#classement.modifieLe()}
            where c.locataireId = :#{#classement.locataireId()} and c.recetteId = :#{#classement.recetteId()} and c.version = :versionLue""")
    int mettreAJour(@Param("classement") ClassementMetsJpa classement, @Param("versionLue") long versionLue);
}
