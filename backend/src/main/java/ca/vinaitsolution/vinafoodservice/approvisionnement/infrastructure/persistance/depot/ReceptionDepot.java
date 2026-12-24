package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.enregistrement.ReceptionEnregistrement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ReceptionJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Réceptions du tenant (ADR 0130, 0189), une par livraison de chaque commande (VF-91 : rangs 1, 2, …) ; chaque requête porte le tenant.
 */
public interface ReceptionDepot extends Repository<ReceptionJpa, ReceptionJpa.Cle> {

    /** En-tête de la dernière réception d'une commande (rang le plus élevé), avec le numéro, le site et le fournisseur de la commande. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.enregistrement.ReceptionEnregistrement(
              r, c.numero, c.siteId, c.fournisseurId)
            from ReceptionJpa r join CommandeJpa c on c.locataireId = r.locataireId and c.id = r.commandeId
            where r.locataireId = :locataire and r.commandeId = :commande
              and r.rang = (select max(d.rang) from ReceptionJpa d where d.locataireId = r.locataireId and d.commandeId = r.commandeId)""")
    Optional<ReceptionEnregistrement> deLaCommande(@Param("locataire") UUID locataire, @Param("commande") UUID commande);

    /** Réceptions précédant le rang donné de la commande, de la première à la dernière. */
    @Query("""
            select r from ReceptionJpa r where r.locataireId = :locataire and r.commandeId = :commande and r.rang < :rang
            order by r.rang""")
    List<ReceptionJpa> precedentes(@Param("locataire") UUID locataire, @Param("commande") UUID commande, @Param("rang") int rang);
}
