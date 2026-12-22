package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AvisAlerteJpa;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Avis d'alertes du tenant (VF-50, ADR 0178) : un seul par alerte et par destinataire, lu par son seul destinataire. */
public interface AvisAlertesDepot extends Repository<AvisAlerteJpa, AvisAlerteJpa.Cle> {

    /** Du plus récent au plus ancien ; l'identifiant départage deux avis du même passage. */
    @Query("""
            select a from AvisAlerteJpa a where a.locataireId = :locataire and a.destinataire = :destinataire
            order by a.emisLe desc, a.id""")
    List<AvisAlerteJpa> page(@Param("locataire") UUID locataire, @Param("destinataire") String destinataire, Pageable page);

    long countByLocataireIdAndDestinataire(UUID locataireId, String destinataire);

    long countByLocataireIdAndDestinataireAndLuLeIsNull(UUID locataireId, String destinataire);

    @Query("""
            select a.cle from AvisAlerteJpa a where a.locataireId = :locataire and a.destinataire = :destinataire and a.cle in (:cles)""")
    List<String> avisees(@Param("locataire") UUID locataire, @Param("destinataire") String destinataire,
                         @Param("cles") Collection<String> cles);

    /** 0 ligne si cette alerte est déjà avisée à ce destinataire, même par un passage simultané. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into AvisAlerteJpa (locataireId, id, destinataire, cle, type, siteId, emisLe)
            values (:#{#avis.locataireId()}, :#{#avis.id()}, :#{#avis.destinataire()}, :#{#avis.cle()}, :#{#avis.type()},
              :#{#avis.siteId()}, :#{#avis.emisLe()})
            on conflict (locataireId, cle, destinataire) do nothing""")
    int emettre(@Param("avis") AvisAlerteJpa avis);

    /** Marque lu l'avis non lu du destinataire ; 0 ligne s'il est déjà lu, inconnu ou d'une autre personne. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update AvisAlerteJpa a set a.luLe = :le
            where a.locataireId = :locataire and a.id = :id and a.destinataire = :destinataire and a.luLe is null""")
    int marquerLu(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("destinataire") String destinataire,
                  @Param("le") Instant le);

    /** Vrai si l'avis est celui du destinataire (lu ou non). */
    @Query("""
            select count(a) > 0 from AvisAlerteJpa a
            where a.locataireId = :locataire and a.id = :id and a.destinataire = :destinataire""")
    boolean estAuDestinataire(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("destinataire") String destinataire);
}
