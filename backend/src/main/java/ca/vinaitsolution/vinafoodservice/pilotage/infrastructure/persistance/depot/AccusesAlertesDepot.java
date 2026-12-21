package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.enregistrement.DerniereDecisionEnregistrement;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AccuseAlerteJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Accusés des alertes du tenant, en ajout seul ; seul le dernier accusé d'une clé fait son état. */
public interface AccusesAlertesDepot extends Repository<AccuseAlerteJpa, AccuseAlerteJpa.Cle> {

    /** Dernier accusé de chaque clé demandée (le plus récent, puis le plus grand identifiant à instant égal). */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.enregistrement.DerniereDecisionEnregistrement(r.cle, r.etat)
            from (select a.cle as cle, a.etat as etat,
                    row_number() over (partition by a.cle order by a.accuseLe desc, a.id desc) as rang
                  from AccuseAlerteJpa a where a.locataireId = :locataire and a.cle in (:cles)) r
            where r.rang = 1""")
    List<DerniereDecisionEnregistrement> derniers(@Param("locataire") UUID locataire, @Param("cles") Collection<String> cles);

    AccuseAlerteJpa save(AccuseAlerteJpa accuse);
}
