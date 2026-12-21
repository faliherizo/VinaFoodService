package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.production.application.port.BilansMetsPublies;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.enregistrement.BilanMetsEnregistrement;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.ProductionJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Productions du tenant : requêtes dérivées filtrées explicitement par tenant, bornées à 1 000 lignes (ADR 0009, 0050). */
public interface ProductionDepot extends Repository<ProductionJpa, UUID> {

    List<ProductionJpa> findFirst1000ByLocataireIdAndSiteIdAndJourOrderByTypeRepasIdAscNomMetsAscIdAsc(UUID locataireId, UUID siteId,
                                                                                                      LocalDate jour);

    /**
     * Saisie d'une production : la première saisie d'un mets à un repas insère, toute autre le corrige, y compris deux premières
     * saisies simultanées (resynchronisation de la tablette, ADR 0102) — jamais de violation d'unicité.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ProductionJpa (locataireId, id, siteId, jour, typeRepasId, recetteId, nomMets, planifiee, produite, servie,
              motifEcart, saisiePar, saisieLe)
            values (:#{#ligne.cle().locataireId()}, :#{#ligne.cle().id()}, :#{#ligne.cle().siteId()}, :#{#ligne.cle().jour()},
              :#{#ligne.cle().typeRepasId()}, :#{#ligne.cle().recetteId()}, :#{#ligne.cle().nomMets()},
              :#{#ligne.contenu().planifiee()}, :#{#ligne.contenu().produite()}, :#{#ligne.contenu().servie()},
              :#{#ligne.contenu().motifEcart()}, :#{#ligne.contenu().saisiePar()}, :#{#ligne.contenu().saisieLe()})
            on conflict (locataireId, siteId, jour, typeRepasId, recetteId) do update set nomMets = excluded.nomMets,
              planifiee = excluded.planifiee, produite = excluded.produite, servie = excluded.servie,
              motifEcart = excluded.motifEcart, saisiePar = excluded.saisiePar, saisieLe = excluded.saisieLe""")
    void enregistrer(@Param("ligne") ProductionJpa ligne);

    /**
     * Bilan de chaque mets produit (VF-39) : surplus et pertes en vigueur (une perte corrigée est remplacée par sa correction) sommés
     * chacun par sa sous-requête, pour qu'ils ne se multiplient pas entre eux ; par site, jour, repas puis mets.
     */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.enregistrement.BilanMetsEnregistrement(
              p.siteId, p.jour, p.typeRepasId, p.recetteId, p.nomMets, p.produite, p.servie,
              (select sum(s.portions) from SurplusJpa s where s.locataireId = p.locataireId and s.siteId = p.siteId and s.jour = p.jour
                and s.typeRepasId = p.typeRepasId and s.recetteId = p.recetteId),
              (select sum(x.quantite) from PerteJpa x where x.locataireId = p.locataireId and x.siteId = p.siteId and x.jour = p.jour
                and x.typeRepasId = p.typeRepasId and x.objetNature = 'METS' and x.objetId = p.recetteId
                and not exists (select 1 from PerteJpa c where c.locataireId = x.locataireId and c.corrigeId = x.id)))
            from ProductionJpa p where p.locataireId = :locataire and p.siteId in :#{#demande.sites()}
              and p.jour between :#{#demande.du()} and :#{#demande.au()} and p.produite is not null
            order by p.siteId, p.jour, p.typeRepasId, p.recetteId""")
    List<BilanMetsEnregistrement> bilans(@Param("locataire") UUID locataire, @Param("demande") BilansMetsPublies.Demande demande,
                                         Limit limite);
}
