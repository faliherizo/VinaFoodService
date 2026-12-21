package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PrestataireSiteVue;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.enregistrement.AffectationPrestataireEnregistrement;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.AffectationSiteJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Affectations des partenaires aux sites, toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface AffectationSiteDepot extends Repository<AffectationSiteJpa, AffectationSiteJpa.Cle> {

    /** Vide si l'affectation n'est pas celle de ce partenaire. */
    @Query("""
            select a from AffectationSiteJpa a where a.locataireId = :locataire and a.rattachement.partenaireId = :partenaire and a.id = :id""")
    Optional<AffectationSiteJpa> duPartenaire(@Param("locataire") UUID locataire, @Param("partenaire") UUID partenaire, @Param("id") UUID id);

    /** Les plus récentes d'abord. */
    @Query("""
            select a from AffectationSiteJpa a where a.locataireId = :locataire and a.rattachement.partenaireId = :partenaire
            order by a.periode.debut desc, a.id""")
    List<AffectationSiteJpa> duPartenaire(@Param("locataire") UUID locataire, @Param("partenaire") UUID partenaire, Limit limite);

    @Query("""
            select a from AffectationSiteJpa a where a.locataireId = :locataire and a.rattachement.partenaireId = :partenaire
              and a.rattachement.installationId = :installation order by a.periode.debut, a.id""")
    List<AffectationSiteJpa> duPartenaireAuSite(@Param("locataire") UUID locataire, @Param("partenaire") UUID partenaire,
                                                @Param("installation") UUID installation);

    /** Toutes les affectations d'un site, tous prestataires confondus (fermeture du site, VF-01d). */
    @Query("""
            select a from AffectationSiteJpa a where a.locataireId = :locataire and a.rattachement.installationId = :installation
            order by a.periode.debut, a.id""")
    List<AffectationSiteJpa> duSite(@Param("locataire") UUID locataire, @Param("installation") UUID installation);

    /** Fin exclue : l'accès au site cesse dès le jour de fin. */
    @Query("""
            select distinct a.rattachement.installationId from AffectationSiteJpa a where a.locataireId = :locataire
              and a.rattachement.partenaireId = :partenaire and a.periode.debut <= :jour and (a.periode.fin is null or a.periode.fin > :jour)
            order by a.rattachement.installationId""")
    List<UUID> sitesDesservis(@Param("locataire") UUID locataire, @Param("partenaire") UUID partenaire, @Param("jour") LocalDate jour,
                              Limit limite);

    /** Fixe la fin d'une affectation encore ouverte : 0 ligne si une fin est déjà enregistrée, même par une écriture simultanée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update AffectationSiteJpa a set a.periode.fin = :#{#terminee.periode().fin()}, a.modifieLe = instant
            where a.locataireId = :#{#terminee.locataireId()} and a.id = :#{#terminee.id()}
              and a.rattachement.partenaireId = :#{#terminee.rattachement().partenaireId()} and a.periode.fin is null""")
    int terminer(@Param("terminee") AffectationSiteJpa terminee);

    /** Une ligne par site : l'affectation commencée le plus tard si deux se recouvraient (unicité non garantie par la base, VF-01b). */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.organisation.application.vue.PrestataireSiteVue(r.siteId, r.prestataireId, r.nom)
            from (select a.rattachement.installationId as siteId, p.id as prestataireId, p.description.nom as nom,
                    row_number() over (partition by a.rattachement.installationId order by a.periode.debut desc, a.id) as rang
                  from AffectationSiteJpa a join PartenaireJpa p on p.locataireId = a.locataireId and p.id = a.rattachement.partenaireId
                  where a.locataireId = :locataire and p.nature = 'PRESTATAIRE' and a.periode.debut <= :jour
                    and (a.periode.fin is null or a.periode.fin > :jour)) r
            where r.rang = 1 order by r.siteId""")
    List<PrestataireSiteVue> prestataires(@Param("locataire") UUID locataire, @Param("jour") LocalDate jour, Limit limite);

    /** Affectations des prestataires qui touchent [du, au] : commencées au plus tard le dernier jour, finies après le premier. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.enregistrement.AffectationPrestataireEnregistrement(
              a.rattachement.installationId, p.id, p.description.nom, a.periode.debut, a.periode.fin)
            from AffectationSiteJpa a join PartenaireJpa p on p.locataireId = a.locataireId and p.id = a.rattachement.partenaireId
            where a.locataireId = :locataire and p.nature = 'PRESTATAIRE' and a.periode.debut <= :au
              and (a.periode.fin is null or a.periode.fin > :du)
            order by a.rattachement.installationId, a.periode.debut, p.id""")
    List<AffectationPrestataireEnregistrement> affectationsDesPrestataires(@Param("locataire") UUID locataire, @Param("du") LocalDate du,
                                                                           @Param("au") LocalDate au, Limit limite);
}
