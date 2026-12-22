package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.enregistrement.ReceptionEnregistrement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ReceptionJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Réceptions du tenant (ADR 0130, 0189), une au plus par commande ; chaque requête porte le tenant. */
public interface ReceptionDepot extends Repository<ReceptionJpa, ReceptionJpa.Cle> {

    /** En-tête de la réception d'une commande, avec le numéro, le site et le fournisseur de la commande. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.enregistrement.ReceptionEnregistrement(
              r, c.numero, c.siteId, c.fournisseurId)
            from ReceptionJpa r join CommandeJpa c on c.locataireId = r.locataireId and c.id = r.commandeId
            where r.locataireId = :locataire and r.commandeId = :commande""")
    Optional<ReceptionEnregistrement> deLaCommande(@Param("locataire") UUID locataire, @Param("commande") UUID commande);
}
