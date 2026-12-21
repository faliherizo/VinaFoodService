package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.ParametresNutritionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de nutrition du tenant (ADR 0009). */
public interface ParametresNutritionDepot extends Repository<ParametresNutritionJpa, UUID> {

    Optional<ParametresNutritionJpa> findByLocataireId(UUID locataireId);

    /** Premier enregistrement des paramètres de nutrition (version lue 0) : 0 ligne si une autre écriture l'a devancé (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresNutritionJpa (locataireId, uniteMasseId, version, modifiePar, modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.uniteMasseId()}, :#{#ligne.revision().version()}, :#{#ligne.revision().par()},
              :#{#ligne.revision().le()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("ligne") ParametresNutritionJpa ligne);

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresNutritionJpa p set p.uniteMasseId = :#{#ligne.uniteMasseId()},
              p.version = :#{#ligne.revision().version()}, p.modifiePar = :#{#ligne.revision().par()},
              p.modifieLe = :#{#ligne.revision().le()}
            where p.locataireId = :#{#ligne.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("ligne") ParametresNutritionJpa ligne, @Param("versionLue") long versionLue);
}
