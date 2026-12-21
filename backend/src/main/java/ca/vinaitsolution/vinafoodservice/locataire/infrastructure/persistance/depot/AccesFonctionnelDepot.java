package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.AccesFonctionnelEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.LocataireJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Accès fonctionnel d'un tenant désigné (ADR 0019, ADR 0020) ; la portée est posée par l'adaptateur. */
public interface AccesFonctionnelDepot extends Repository<LocataireJpa, UUID> {

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.AccesFonctionnelEnregistrement(
              l.modulesInactifs, l.offreId)
            from LocataireJpa l where l.id = :id""")
    Optional<AccesFonctionnelEnregistrement> acces(@Param("id") UUID id);

    /** Absent sans offre ou sans plafond : la jointure ne rend rien, ou un plafond nul que le filtre écarte. */
    @Query("""
            select o.plafondLicences from LocataireJpa l join OffreJpa o on o.offreId = l.offreId
            where l.id = :id and o.plafondLicences is not null""")
    Optional<Integer> plafondLicences(@Param("id") UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update LocataireJpa l set l.modulesInactifs = :inactifs, l.offreId = :offre, l.modifieLe = instant where l.id = :id")
    void definir(@Param("id") UUID id, @Param("inactifs") String[] inactifs, @Param("offre") UUID offre);
}
