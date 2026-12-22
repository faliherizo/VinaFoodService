package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.DemandeRemboursementJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.RetourJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Demandes de remboursement du tenant (ADR 0130, 0189), une au plus par réception, et leurs retours par nom de denrée. */
public interface RemboursementDepot extends Repository<DemandeRemboursementJpa, DemandeRemboursementJpa.Cle> {

    Optional<DemandeRemboursementJpa> findByLocataireIdAndReceptionId(UUID locataireId, UUID receptionId);

    @Query("""
            select t from RetourJpa t where t.locataireId = :locataire and t.demandeId = :demande order by t.denreeNom, t.denreeId""")
    List<RetourJpa> retours(@Param("locataire") UUID locataire, @Param("demande") UUID demande);
}
