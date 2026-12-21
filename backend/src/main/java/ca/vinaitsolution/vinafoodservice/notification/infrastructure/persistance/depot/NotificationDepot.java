package ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ReservationFile;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.jpa.NotificationJpa;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface NotificationDepot extends JpaRepository<NotificationJpa, NotificationJpa.Cle> {

    /** Lot en attente, verrouillé : deux instances de l'API n'expédient jamais la même notification. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = ReservationFile.DELAI_VERROU, value = ReservationFile.SAUTER_TENUES))
    @Query("SELECT n FROM NotificationJpa n WHERE n.locataireId = :locataire AND n.suivi.statut = 'EN_ATTENTE' ORDER BY n.preparee, n.id")
    List<NotificationJpa> enAttente(@Param("locataire") UUID locataire, Limit limite);

    @Query("SELECT n FROM NotificationJpa n WHERE n.locataireId = :locataire ORDER BY n.preparee DESC, n.id")
    Page<NotificationJpa> recentes(@Param("locataire") UUID locataire, Pageable page);
}
