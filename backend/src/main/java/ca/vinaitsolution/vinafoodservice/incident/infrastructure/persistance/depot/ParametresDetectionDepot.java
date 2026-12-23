package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa.SeuilsDetectionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Clé = tenant ; la RLS reste le second rideau. */
public interface SeuilsDetectionDepot extends Repository<SeuilsDetectionJpa, UUID> {

    Optional<SeuilsDetectionJpa> findByLocataireId(UUID locataireId);

    /** Crée ou remplace les seuils du tenant en une instruction : deux définitions concurrentes ne se heurtent pas. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into SeuilsDetectionJpa (locataireId, seuil, fenetreMinutes) values (:locataire, :seuil, :fenetre)
            on conflict (locataireId) do update set seuil = excluded.seuil, fenetreMinutes = excluded.fenetreMinutes""")
    void enregistrer(@Param("locataire") UUID locataire, @Param("seuil") int seuil, @Param("fenetre") int fenetreMinutes);
}
