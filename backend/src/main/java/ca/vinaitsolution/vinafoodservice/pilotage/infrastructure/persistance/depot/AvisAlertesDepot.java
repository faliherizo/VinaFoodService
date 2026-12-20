package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AvisAlerteJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Avis d'alertes du tenant (VF-50) : lecture par destinataire. */
public interface AvisAlertesDepot extends Repository<AvisAlerteJpa, AvisAlerteJpa.Cle> {

    @Query(value = "SELECT * FROM pilotage.avis_alerte WHERE locataire_id = :locataire AND destinataire = :destinataire "
            + "ORDER BY emis_le DESC, id LIMIT :taille OFFSET :decalage", nativeQuery = true)
    List<AvisAlerteJpa> page(@Param("locataire") UUID locataire, @Param("destinataire") String destinataire, @Param("taille") int taille,
                             @Param("decalage") long decalage);

    long countByLocataireIdAndDestinataire(UUID locataireId, String destinataire);

    long countByLocataireIdAndDestinataireAndLuLeIsNull(UUID locataireId, String destinataire);

    @Query(value = "SELECT cle FROM pilotage.avis_alerte WHERE locataire_id = :locataire AND destinataire = :destinataire "
            + "AND cle IN (:cles)", nativeQuery = true)
    List<String> avisees(@Param("locataire") UUID locataire, @Param("destinataire") String destinataire,
                         @Param("cles") Collection<String> cles);
}
