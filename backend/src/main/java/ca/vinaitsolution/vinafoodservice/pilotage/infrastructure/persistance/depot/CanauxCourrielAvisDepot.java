package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.CanalCourrielAvisJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Canaux courriel des avis (VF-59) : par personne ; les consentis d'un passage, verrouillés. */
public interface CanauxCourrielAvisDepot extends Repository<CanalCourrielAvisJpa, CanalCourrielAvisJpa.Cle> {

    Optional<CanalCourrielAvisJpa> findByLocataireIdAndDestinataire(UUID locataireId, String destinataire);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CanalCourrielAvisJpa c WHERE c.locataireId = :locataire AND c.destinataire IN :destinataires "
            + "AND c.consentement.consentiLe IS NOT NULL ORDER BY c.destinataire")
    List<CanalCourrielAvisJpa> consentis(@Param("locataire") UUID locataire, @Param("destinataires") Collection<String> destinataires);
}
