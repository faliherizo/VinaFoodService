package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.ReleveLicencesJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.UUID;

/** Relevés des licences (ADR 0114), toujours filtrés par tenant ; la RLS reste le second rideau. */
public interface ReleveLicencesDepot extends Repository<ReleveLicencesJpa, ReleveLicencesJpa.Cle> {

    /** Ajout seul et idempotent : un second relevé du même jour n'écrit rien (0 ligne) et laisse le premier intact. */
    @Modifying(flushAutomatically = true)
    @Query("""
            insert into ReleveLicencesJpa (locataireId, jour, utilisateursActifs, sitesActifs, releveLe)
            values (:#{#releve.locataire().valeur()}, :#{#releve.moment().jour()}, :#{#releve.utilisateursActifs().valeur()},
              :#{#releve.sitesActifs().valeur()}, :#{#releve.moment().releveLe()})
            on conflict (locataireId, jour) do nothing""")
    int ajouter(@Param("releve") ReleveLicences releve);

    /** Bornes incluses et toujours fournies ; l'ordre suit la clé primaire, à rebours. */
    @Query(value = """
            select new ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReleveLicencesVue(
              r.jour, r.utilisateursActifs, r.sitesActifs, r.releveLe)
            from ReleveLicencesJpa r where r.locataireId = :locataire and r.jour between :du and :au
            order by r.jour desc""", countQuery = """
            select count(r) from ReleveLicencesJpa r where r.locataireId = :locataire and r.jour between :du and :au""")
    Page<ReleveLicencesVue> releves(@Param("locataire") UUID locataire, @Param("du") LocalDate du, @Param("au") LocalDate au,
                                    Pageable page);
}
