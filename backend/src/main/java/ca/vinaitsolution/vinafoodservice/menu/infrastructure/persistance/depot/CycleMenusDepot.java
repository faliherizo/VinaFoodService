package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.application.vue.CyclesSitePubliesVue;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CycleMenusJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Cycles de menus du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface CycleMenusDepot extends Repository<CycleMenusJpa, UUID> {

    Optional<CycleMenusJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Nouvelle version d'un cycle (au plus une : contrainte {@code cycle_menus_precedente_uk}, VF-90). */
    Optional<CycleMenusJpa> findByLocataireIdAndPrecedenteId(UUID locataireId, UUID precedenteId);

    Page<CycleMenusJpa> findByLocataireIdOrderByDebutDescIdAsc(UUID locataireId, Pageable page);

    /** Cycles d'un site dans un état, commencés au plus tard ce jour, du plus récent au plus ancien début (au plus 20 : VF-09). */
    List<CycleMenusJpa> findTop20ByLocataireIdAndSiteIdAndEtatAndDebutLessThanEqualOrderByDebutDescIdAsc(UUID locataireId, UUID siteId,
                                                                                                        String etat, LocalDate debut);

    Page<CycleMenusJpa> findByLocataireIdAndSiteIdInOrderByDebutDescIdAsc(UUID locataireId, Collection<UUID> sites, Pageable page);

    /** Une ligne par site qui a au moins un cycle dans cet état (index {@code cycle_menus_site_ix}). */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.menu.application.vue.CyclesSitePubliesVue(c.siteId, count(c))
            from CycleMenusJpa c where c.locataireId = :locataire and c.siteId in (:sites) and c.etat = :etat group by c.siteId""")
    List<CyclesSitePubliesVue> decomptes(@Param("locataire") UUID locataire, @Param("sites") Collection<UUID> sites,
                                         @Param("etat") String etat);

    /** État, version et validation du cycle sur la version lue (ADR 0120) : 0 ligne si une autre écriture l'a dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CycleMenusJpa c set c.etat = :#{#cycle.etat()}, c.version = :#{#cycle.suivi().version()},
              c.modifiePar = :#{#cycle.suivi().modification().orElse(null)?.par()},
              c.modifieLe = :#{#cycle.suivi().modification().orElse(null)?.le()},
              c.soumisPar = :#{#cycle.suivi().soumission().orElse(null)?.par()},
              c.soumisLe = :#{#cycle.suivi().soumission().orElse(null)?.le()},
              c.decidePar = :#{#cycle.suivi().decision().orElse(null)?.par()},
              c.decideLe = :#{#cycle.suivi().decision().orElse(null)?.le()},
              c.commentaireRetour = :#{#cycle.suivi().commentaireRetour().orElse(null)},
              c.reglesFigeesLe = :#{#cycle.suivi().reglesFigeesLe().orElse(null)}
            where c.locataireId = :#{#cycle.locataireId()} and c.id = :#{#cycle.id()} and c.version = :versionLue""")
    int enregistrerSuivi(@Param("cycle") CycleMenusJpa cycle, @Param("versionLue") long versionLue);

    /**
     * Prend le cycle pour en changer les journées d'exception (VF-08, revue C9) : sa version est incrémentée ; 0 ligne s'il a été soumis,
     * approuvé, ou modifié depuis la lecture ({@code cycle} porte la version lue).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CycleMenusJpa c set c.version = c.version + 1
            where c.locataireId = :#{#cycle.locataireId()} and c.id = :#{#cycle.id()} and c.version = :#{#cycle.suivi().version()}
              and c.etat in (:modifiables)""")
    int prendreSiModifiable(@Param("cycle") CycleMenusJpa cycle, @Param("modifiables") Collection<String> modifiables);
}
