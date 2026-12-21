package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPopulariteJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de la popularité du tenant (ADR 0009). */
public interface ParametresPopulariteDepot extends Repository<ParametresPopulariteJpa, UUID> {

    Optional<ParametresPopulariteJpa> findByLocataireId(UUID locataireId);

    /** Premier enregistrement des paramètres de la popularité (version lue 0) : 0 ligne si une autre écriture l'a devancé (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresPopulariteJpa (locataireId, strategie, fenetreJours, ecartSaisonJours, minimumObservations, version,
              modifiePar, modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.reglage().strategie()}, :#{#ligne.reglage().fenetreJours()},
              :#{#ligne.reglage().ecartSaisonJours()}, :#{#ligne.reglage().minimumObservations()}, :#{#ligne.revision().version()},
              :#{#ligne.revision().par()}, :#{#ligne.revision().le()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("ligne") ParametresPopulariteJpa ligne);

    /** Écriture conditionnelle sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresPopulariteJpa p set p.strategie = :#{#ligne.reglage().strategie()},
              p.fenetreJours = :#{#ligne.reglage().fenetreJours()}, p.ecartSaisonJours = :#{#ligne.reglage().ecartSaisonJours()},
              p.minimumObservations = :#{#ligne.reglage().minimumObservations()}, p.version = :#{#ligne.revision().version()},
              p.modifiePar = :#{#ligne.revision().par()}, p.modifieLe = :#{#ligne.revision().le()}
            where p.locataireId = :#{#ligne.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("ligne") ParametresPopulariteJpa ligne, @Param("versionLue") long versionLue);
}
