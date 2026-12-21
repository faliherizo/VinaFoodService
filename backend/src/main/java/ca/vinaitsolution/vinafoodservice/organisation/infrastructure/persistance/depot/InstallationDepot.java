package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.InstallationJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Toujours filtré par tenant ; la RLS reste le second rideau. */
public interface InstallationDepot extends Repository<InstallationJpa, InstallationJpa.Cle> {

    Optional<InstallationJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<InstallationJpa> findByLocataireIdOrderByDescriptionCode(UUID locataireId, Limit limite);

    /** Sites actifs au jour donné (VF-32) : ouverture incluse, fermeture exclue. */
    @Query("""
            select count(i) from InstallationJpa i where i.locataireId = :locataire and i.implantation.activeDu <= :jour
              and (i.implantation.activeAu is null or i.implantation.activeAu > :jour)""")
    long nombreActifs(@Param("locataire") UUID locataire, @Param("jour") LocalDate jour);

    /**
     * Écriture conditionnelle (verrou optimiste, ADR 0040) : 0 ligne si une autre écriture a changé la version lue. Le code et le
     * type ne sont jamais réécrits. La session est vidée : l'appelant relit la version réellement enregistrée.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update InstallationJpa i set i.description.nom = :#{#site.description().nom()},
              i.implantation.regionId = :#{#site.implantation().regionId()}, i.implantation.fuseau = :#{#site.implantation().fuseau()},
              i.implantation.capacite = :#{#site.implantation().capacite()}, i.implantation.activeAu = :#{#site.implantation().activeAu()},
              i.revision.version = :#{#site.revision().version()}, i.revision.modifiePar = :#{#site.revision().modifiePar()},
              i.revision.modifieLe = :#{#site.revision().modifieLe()}
            where i.locataireId = :#{#site.locataireId()} and i.id = :#{#site.id()} and i.revision.version = :versionLue""")
    int mettreAJour(@Param("site") InstallationJpa site, @Param("versionLue") long versionLue);
}
