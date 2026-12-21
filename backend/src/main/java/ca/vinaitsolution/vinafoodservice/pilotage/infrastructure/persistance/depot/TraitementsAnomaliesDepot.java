package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.enregistrement.DerniereDecisionEnregistrement;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.TraitementAnomalieJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Traitements des anomalies du tenant, en ajout seul ; seul le dernier traitement d'une clé fait son état. */
public interface TraitementsAnomaliesDepot extends Repository<TraitementAnomalieJpa, TraitementAnomalieJpa.Cle> {

    /** Dernier traitement de chaque clé demandée (le plus récent, puis le plus grand identifiant à instant égal). */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.enregistrement.DerniereDecisionEnregistrement(r.cle, r.decision)
            from (select t.cle as cle, t.decision as decision,
                    row_number() over (partition by t.cle order by t.traiteLe desc, t.id desc) as rang
                  from TraitementAnomalieJpa t where t.locataireId = :locataire and t.cle in (:cles)) r
            where r.rang = 1""")
    List<DerniereDecisionEnregistrement> derniers(@Param("locataire") UUID locataire, @Param("cles") Collection<String> cles);

    /**
     * Clés des anomalies de ces sites dont le dernier traitement les exclut des calculs, sur une donnée de repas (présence ou
     * production) dont le jour tombe dans la période. La clé s'écrit « type:nature:site|jour|type de repas:repère » : la nature suit le
     * premier deux-points, le jour (10 caractères) la première barre.
     */
    @Query("""
            select r.cle
            from (select t.cle as cle, t.decision as decision,
                    row_number() over (partition by t.cle order by t.traiteLe desc, t.id desc) as rang
                  from TraitementAnomalieJpa t
                  where t.locataireId = :locataire and t.siteId in (:sites)
                    and (substring(t.cle, locate(':', t.cle) + 1, 9) = 'PRESENCE:' or substring(t.cle, locate(':', t.cle) + 1, 11) = 'PRODUCTION:')
                    and substring(t.cle, locate('|', t.cle) + 1, 10) between :#{#periode.du()} and :#{#periode.au()}) r
            where r.rang = 1 and r.decision = 'EXCLUE' order by r.cle""")
    List<String> exclues(@Param("locataire") UUID locataire, @Param("sites") Collection<UUID> sites, @Param("periode") Periode periode,
                         Limit limite);

    /** Bornes incluses, au format des jours portés par les clés (ISO 8601). */
    record Periode(String du, String au) {
    }

    TraitementAnomalieJpa save(TraitementAnomalieJpa traitement);
}
