package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.PhotoConstatJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Photos de non-conformité du tenant (VF-91, ADR 0203), en ajout seul ; chaque requête porte le tenant. */
public interface PhotoConstatDepot extends Repository<PhotoConstatJpa, PhotoConstatJpa.Cle> {

    long countByLocataireIdAndReceptionIdAndDenreeId(UUID locataireId, UUID receptionId, UUID denreeId);

    /** Photos d'une réception, par article puis par dépôt (au plus trois par article). */
    List<PhotoConstatJpa> findByLocataireIdAndReceptionIdOrderByDenreeIdAscDeposeeLeAscIdAsc(UUID locataireId, UUID receptionId);

    /** La photo, si elle est jointe à une réception de la commande. */
    @Query("""
            select p from PhotoConstatJpa p join ReceptionJpa r on r.locataireId = p.locataireId and r.id = p.receptionId
            where p.locataireId = :locataire and p.id = :photo and r.commandeId = :commande""")
    Optional<PhotoConstatJpa> deLaCommande(@Param("locataire") UUID locataire, @Param("commande") UUID commande,
                                           @Param("photo") UUID photo);
}
