package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.DemandeTraiteurJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/** Demandes de traiteur du tenant : requêtes filtrées explicitement par tenant, paramétrées, paginées (ADR 0009). */
public interface DemandeTraiteurDepot extends Repository<DemandeTraiteurJpa, UUID> {

    Optional<DemandeTraiteurJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Demandes d'une personne, les plus récentes d'abord. */
    @Query(value = "SELECT d FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.demandeur = :demandeur "
            + "ORDER BY d.demandeeLe DESC, d.id DESC",
            countQuery = "SELECT COUNT(d) FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.demandeur = :demandeur")
    Page<DemandeTraiteurJpa> duDemandeur(@Param("locataire") UUID locataire, @Param("demandeur") String demandeur, Pageable page);

    /** Demandes d'un site dans les états retenus, par jour et heure du service. */
    @Query(value = "SELECT d FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.siteId = :site AND d.etat IN :etats "
            + "ORDER BY d.jour ASC, d.heure ASC, d.id ASC",
            countQuery = "SELECT COUNT(d) FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.siteId = :site "
                    + "AND d.etat IN :etats")
    Page<DemandeTraiteurJpa> duSite(@Param("locataire") UUID locataire, @Param("site") UUID site,
                                    @Param("etats") Collection<String> etats, Pageable page);
}
