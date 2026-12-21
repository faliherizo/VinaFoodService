package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ParametresImputationJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de l'imputation des services de traiteur du tenant (une ligne au plus). */
public interface ParametresImputationDepot extends Repository<ParametresImputationJpa, UUID> {

    Optional<ParametresImputationJpa> findByLocataireId(UUID locataireId);

    /** Premiers paramètres du tenant : 0 ligne si une autre écriture les a déjà insérés. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresImputationJpa (locataireId, categorie, version, modifiePar, modifieLe)
            values (:#{#parametres.locataireId()}, :#{#parametres.contenu().categorie()},
              :#{#parametres.contenu().version()}, :#{#parametres.contenu().par()}, :#{#parametres.contenu().le()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("parametres") ParametresImputationJpa premiers);

    /** Écriture conditionnelle (ADR 0040) : 0 ligne si la version lue est dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresImputationJpa p set p.categorie = :#{#parametres.contenu().categorie()},
              p.version = :#{#parametres.contenu().version()}, p.modifiePar = :#{#parametres.contenu().par()},
              p.modifieLe = :#{#parametres.contenu().le()}
            where p.locataireId = :#{#parametres.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("parametres") ParametresImputationJpa nouveaux, @Param("versionLue") long versionLue);
}
