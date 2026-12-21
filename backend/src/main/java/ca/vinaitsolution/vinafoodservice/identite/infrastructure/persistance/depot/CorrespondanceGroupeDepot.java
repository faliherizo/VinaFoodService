package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CorrespondanceGroupeJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Correspondances groupe → rôle du tenant (EF-31). */
public interface CorrespondanceGroupeDepot extends Repository<CorrespondanceGroupeJpa, UUID> {

    /** Insère la correspondance ; 0 si ce groupe donne déjà ce rôle dans le tenant. */
    @Modifying(flushAutomatically = true)
    @Query("""
            insert into CorrespondanceGroupeJpa (locataireId, id, groupe, roleId) values (:locataire, :id, :groupe, :role)
            on conflict (locataireId, groupe, roleId) do nothing""")
    int inserer(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("groupe") String groupe, @Param("role") UUID role);

    @Modifying(flushAutomatically = true)
    @Query("delete from CorrespondanceGroupeJpa c where c.locataireId = :locataire and c.id = :id")
    int supprimer(@Param("locataire") UUID locataire, @Param("id") UUID id);

    List<CorrespondanceGroupeJpa> findFirst500ByLocataireIdOrderByGroupe(UUID locataireId);

    Page<CorrespondanceGroupeJpa> findByLocataireIdOrderByGroupeAscIdAsc(UUID locataireId, Pageable page);
}
