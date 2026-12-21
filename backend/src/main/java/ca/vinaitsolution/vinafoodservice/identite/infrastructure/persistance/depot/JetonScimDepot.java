package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.JetonScimJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JetonScimDepot extends JpaRepository<JetonScimJpa, UUID> {

    /** Instant d'émission seul : l'empreinte du secret n'est jamais lue pour l'administration. */
    @Query("select new ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue(j.emisLe) from JetonScimJpa j where j.locataireId = :locataire")
    Optional<EtatJetonScimVue> etat(@Param("locataire") UUID locataire);
}
