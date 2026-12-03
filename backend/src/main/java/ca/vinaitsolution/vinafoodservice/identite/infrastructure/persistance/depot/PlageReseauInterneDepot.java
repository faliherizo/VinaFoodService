package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.PlageReseauInterneJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Plages réseau internes du tenant (EF-33). */
public interface PlageReseauInterneDepot extends Repository<PlageReseauInterneJpa, UUID> {

    /** Insère la plage ; 0 si elle est déjà déclarée dans le tenant. */
    @Modifying
    @Query(value = "INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) "
            + "VALUES (:locataire, :id, :plage, :libelle) ON CONFLICT (locataire_id, plage) DO NOTHING", nativeQuery = true)
    int inserer(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("plage") String plage, @Param("libelle") String libelle);

    @Modifying
    @Query(value = "DELETE FROM identite.plage_reseau_interne WHERE locataire_id = :locataire AND id = :id", nativeQuery = true)
    int supprimer(@Param("locataire") UUID locataire, @Param("id") UUID id);

    List<PlageReseauInterneJpa> findFirst200ByLocataireIdOrderByPlage(UUID locataireId);

    Page<PlageReseauInterneJpa> findByLocataireIdOrderByPlageAscIdAsc(UUID locataireId, Pageable page);
}
