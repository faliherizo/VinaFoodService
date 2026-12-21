package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.RoleJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes dérivées toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface RoleDepot extends JpaRepository<RoleJpa, UUID> {

    Optional<RoleJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<RoleJpa> findFirst200ByLocataireIdOrderByCode(UUID locataireId);

    List<RoleJpa> findByLocataireIdAndIdIn(UUID locataireId, Collection<UUID> ids);

    /** Rôles du tenant par nom (VF-50) : leurs permissions ne sont pas lues. */
    @Query("select new ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue(r.id, r.nom) from RoleJpa r where r.locataireId = :locataire order by r.nom, r.id")
    List<RoleTenantVue> parNom(@Param("locataire") UUID locataire);
}
