package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.OffreJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Catalogue des offres ; la portée plateforme est posée par l'adaptateur (ADR 0020). */
public interface OffreDepot extends JpaRepository<OffreJpa, UUID> {

    List<OffreJpa> findAllByOrderByCodeAsc(Limit limite);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM locataire.locataire WHERE offre_id = :offre)", nativeQuery = true)
    boolean estAttribuee(@Param("offre") UUID offre);

    @Query(value = "SELECT o.* FROM plateforme.offre o JOIN locataire.locataire l ON l.offre_id = o.offre_id "
            + "WHERE l.locataire_id = :locataire", nativeQuery = true)
    Optional<OffreJpa> souscritePar(@Param("locataire") UUID locataire);
}
