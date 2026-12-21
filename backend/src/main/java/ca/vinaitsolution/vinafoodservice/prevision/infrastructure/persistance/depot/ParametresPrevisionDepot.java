package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPrevisionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de prévision du tenant (ADR 0009). */
public interface ParametresPrevisionDepot extends Repository<ParametresPrevisionJpa, UUID> {

    Optional<ParametresPrevisionJpa> findByLocataireId(UUID locataireId);

    /** Premier enregistrement des paramètres de prévision (version lue 0) : 0 ligne si une autre écriture l'a devancé (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresPrevisionJpa (locataireId, strategie, fenetreJours, minimumObservations, version, modifiePar,
              modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.reglage().strategie()}, :#{#ligne.reglage().fenetreJours()},
              :#{#ligne.reglage().minimumObservations()}, :#{#ligne.revision().version()}, :#{#ligne.revision().par()},
              :#{#ligne.revision().le()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("ligne") ParametresPrevisionJpa ligne);

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresPrevisionJpa p set p.strategie = :#{#ligne.reglage().strategie()},
              p.fenetreJours = :#{#ligne.reglage().fenetreJours()}, p.minimumObservations = :#{#ligne.reglage().minimumObservations()},
              p.version = :#{#ligne.revision().version()}, p.modifiePar = :#{#ligne.revision().par()},
              p.modifieLe = :#{#ligne.revision().le()}
            where p.locataireId = :#{#ligne.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("ligne") ParametresPrevisionJpa ligne, @Param("versionLue") long versionLue);
}
