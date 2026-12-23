package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa.ParametresDetectionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Règles de détection du tenant (une ligne au plus) ; la RLS reste le second rideau. */
public interface ParametresDetectionDepot extends Repository<ParametresDetectionJpa, UUID> {

    Optional<ParametresDetectionJpa> findByLocataireId(UUID locataireId);

    /** Premières règles du tenant (version lue 0) : 0 ligne si une autre écriture les a déjà insérées (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresDetectionJpa (locataireId, echecsSeuil, echecsFenetreMinutes, exportsSeuil, exportsFenetreMinutes,
              version, modifiePar, modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.echecs().seuil()}, :#{#ligne.echecs().fenetreMinutes()},
              :#{#ligne.exports().seuil()}, :#{#ligne.exports().fenetreMinutes()}, :#{#ligne.revision().version()},
              :#{#ligne.revision().par()}, :#{#ligne.revision().le()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("ligne") ParametresDetectionJpa ligne);

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresDetectionJpa p set p.echecsSeuil = :#{#ligne.echecs().seuil()},
              p.echecsFenetreMinutes = :#{#ligne.echecs().fenetreMinutes()}, p.exportsSeuil = :#{#ligne.exports().seuil()},
              p.exportsFenetreMinutes = :#{#ligne.exports().fenetreMinutes()}, p.version = :#{#ligne.revision().version()},
              p.modifiePar = :#{#ligne.revision().par()}, p.modifieLe = :#{#ligne.revision().le()}
            where p.locataireId = :#{#ligne.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("ligne") ParametresDetectionJpa ligne, @Param("versionLue") long versionLue);
}
