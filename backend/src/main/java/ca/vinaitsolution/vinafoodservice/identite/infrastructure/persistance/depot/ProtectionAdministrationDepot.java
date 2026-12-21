package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ProtectionAdministrationJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProtectionAdministrationDepot extends JpaRepository<ProtectionAdministrationJpa, UUID> {

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue(
              p.secondFacteurExige, p.preuve)
            from ProtectionAdministrationJpa p where p.locataireId = :locataire""")
    Optional<ProtectionAdministrationVue> vue(@Param("locataire") UUID locataire);
}
