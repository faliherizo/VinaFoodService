package ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.jpa.DestinatairesJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

/** Clé = tenant ; la RLS reste le second rideau. */
public interface DestinatairesDepot extends JpaRepository<DestinatairesJpa, UUID> {

    /** Crée la ligne du tenant si elle manque : deux premières désignations concurrentes n'en insèrent qu'une. */
    @Modifying
    @Query(value = "INSERT INTO notification.destinataires (locataire_id) VALUES (:locataire) ON CONFLICT (locataire_id) DO NOTHING",
            nativeQuery = true)
    void initialiser(@Param("locataire") UUID locataire);
}
