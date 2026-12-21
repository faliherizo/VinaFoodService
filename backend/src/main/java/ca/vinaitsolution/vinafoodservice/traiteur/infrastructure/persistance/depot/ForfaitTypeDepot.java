package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ForfaitTypeJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Forfaits par personne du tenant (au plus 50, borne du domaine), remplacés en bloc. */
public interface ForfaitTypeDepot extends Repository<ForfaitTypeJpa, ForfaitTypeJpa.Cle> {

    List<ForfaitTypeJpa> findByLocataireIdOrderByMontantParPersonneAscTypeTraiteurIdAsc(UUID locataireId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ForfaitTypeJpa f where f.locataireId = :locataire")
    void effacer(@Param("locataire") UUID locataire);
}
