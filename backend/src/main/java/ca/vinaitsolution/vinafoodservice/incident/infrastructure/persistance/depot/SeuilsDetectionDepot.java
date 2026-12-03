package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa.SeuilsDetectionJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

/** Clé = tenant ; la RLS reste le second rideau. */
public interface SeuilsDetectionDepot extends JpaRepository<SeuilsDetectionJpa, UUID> {

    /** Crée ou remplace les seuils du tenant en une instruction : deux définitions concurrentes ne se heurtent pas. */
    @Modifying
    @Query(value = "INSERT INTO incident.seuils_detection (locataire_id, seuil, fenetre_minutes) VALUES (:locataire, :seuil, :fenetre) "
            + "ON CONFLICT (locataire_id) DO UPDATE SET seuil = EXCLUDED.seuil, fenetre_minutes = EXCLUDED.fenetre_minutes", nativeQuery = true)
    void enregistrer(@Param("locataire") UUID locataire, @Param("seuil") int seuil, @Param("fenetre") int fenetreMinutes);
}
