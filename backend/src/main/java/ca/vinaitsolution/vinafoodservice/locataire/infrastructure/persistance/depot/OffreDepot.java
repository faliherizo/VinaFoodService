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

    @Query("select count(l) > 0 from LocataireJpa l where l.offreId = :offre")
    boolean estAttribuee(@Param("offre") UUID offre);

    @Query("select o from OffreJpa o join LocataireJpa l on l.offreId = o.offreId where l.id = :locataire")
    Optional<OffreJpa> souscritePar(@Param("locataire") UUID locataire);
}
