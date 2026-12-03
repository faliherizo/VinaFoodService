package ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.jpa.NotificationJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface NotificationDepot extends JpaRepository<NotificationJpa, NotificationJpa.Cle> {

    /** Lot en attente, verrouillé : deux instances de l'API n'expédient jamais la même notification. */
    @Query(value = "SELECT * FROM notification.notification WHERE locataire_id = :locataire AND statut = 'EN_ATTENTE' ORDER BY preparee, id "
            + "LIMIT :limite FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<NotificationJpa> enAttente(@Param("locataire") UUID locataire, @Param("limite") int limite);

    @Query("SELECT n FROM NotificationJpa n WHERE n.locataireId = :locataire ORDER BY n.preparee DESC, n.id")
    Page<NotificationJpa> recentes(@Param("locataire") UUID locataire, Pageable page);
}
