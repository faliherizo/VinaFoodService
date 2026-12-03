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
    @Modifying
    @Query(value = "INSERT INTO identite.correspondance_groupe (locataire_id, id, groupe, role_id) "
            + "VALUES (:locataire, :id, :groupe, :role) ON CONFLICT (locataire_id, groupe, role_id) DO NOTHING", nativeQuery = true)
    int inserer(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("groupe") String groupe, @Param("role") UUID role);

    @Modifying
    @Query(value = "DELETE FROM identite.correspondance_groupe WHERE locataire_id = :locataire AND id = :id", nativeQuery = true)
    int supprimer(@Param("locataire") UUID locataire, @Param("id") UUID id);

    List<CorrespondanceGroupeJpa> findFirst500ByLocataireIdOrderByGroupe(UUID locataireId);

    Page<CorrespondanceGroupeJpa> findByLocataireIdOrderByGroupeAscIdAsc(UUID locataireId, Pageable page);
}
