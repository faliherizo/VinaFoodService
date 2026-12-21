package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.DemandeTraiteurJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/** Demandes de traiteur du tenant : requêtes filtrées explicitement par tenant, paramétrées, paginées (ADR 0009). */
public interface DemandeTraiteurDepot extends Repository<DemandeTraiteurJpa, DemandeTraiteurJpa.Identifiant> {

    Optional<DemandeTraiteurJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Demandes d'une personne, les plus récentes d'abord. */
    @Query(value = "SELECT d FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.demandeur = :demandeur "
            + "ORDER BY d.demandeeLe DESC, d.id DESC",
            countQuery = "SELECT COUNT(*) FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.demandeur = :demandeur")
    Page<DemandeTraiteurJpa> duDemandeur(@Param("locataire") UUID locataire, @Param("demandeur") String demandeur, Pageable page);

    /** Demandes d'un site dans les états retenus, par jour et heure du service. */
    @Query(value = "SELECT d FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.siteId = :site AND d.etat IN :etats "
            + "ORDER BY d.jour ASC, d.heure ASC, d.id ASC",
            countQuery = "SELECT COUNT(*) FROM DemandeTraiteurJpa d WHERE d.locataireId = :locataire AND d.siteId = :site "
                    + "AND d.etat IN :etats")
    Page<DemandeTraiteurJpa> duSite(@Param("locataire") UUID locataire, @Param("site") UUID site,
                                    @Param("etats") Collection<String> etats, Pageable page);

    /**
     * Écriture conditionnelle (ADR 0040) : 0 ligne si une autre écriture a dépassé la version chargée. Site, demandeur et instant du
     * dépôt ne sont jamais réécrits.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update DemandeTraiteurJpa d set d.typeTraiteurId = :#{#demande.besoin().typeTraiteurId()}, d.jour = :#{#demande.besoin().jour()},
              d.heure = :#{#demande.besoin().heure()}, d.personnes = :#{#demande.besoin().personnes()}, d.lieu = :#{#demande.besoin().lieu()},
              d.restrictions = :#{#demande.besoin().restrictions()}, d.remarques = :#{#demande.besoin().remarques()},
              d.etat = :#{#demande.suivi().etat()}, d.message = :#{#demande.suivi().message()},
              d.coutEstime = :#{#demande.suivi().coutEstime()}, d.coutPartiel = :#{#demande.suivi().coutPartiel()},
              d.version = :#{#demande.suivi().version()}, d.courrielAvis = :#{#demande.suivi().courrielAvis()}
            where d.locataireId = :#{#demande.cle().locataireId()} and d.id = :#{#demande.cle().id()} and d.version = :versionChargee""")
    int mettreAJour(@Param("demande") DemandeTraiteurJpa demande, @Param("versionChargee") long versionChargee);
}
