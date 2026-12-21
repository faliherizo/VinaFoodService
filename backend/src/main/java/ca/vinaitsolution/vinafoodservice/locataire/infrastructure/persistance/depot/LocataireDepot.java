package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.LocataireEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.LocataireJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Registre des tenants. L'adaptateur pose la portée (ADR 0011) : plateforme pour la console, celle du tenant pour le contrôle du tenant
 * actif, à qui la base ne montre alors que sa ligne. Les lectures sans identifiant couvrent tout le registre : portée plateforme seule.
 */
public interface LocataireDepot extends Repository<LocataireJpa, UUID> {

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.LocataireEnregistrement(
              l.id, l.profil, l.administrateurInitial, l.motifSuspension)
            from LocataireJpa l where l.id = :id""")
    Optional<LocataireEnregistrement> parIdentifiant(@Param("id") UUID id);

    @Query(value = """
            select new ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.LocataireEnregistrement(
              l.id, l.profil, l.administrateurInitial, l.motifSuspension)
            from LocataireJpa l order by l.profil.code""", countQuery = "select count(l) from LocataireJpa l")
    Page<LocataireEnregistrement> registre(Pageable page);

    @Query(value = "select l.id from LocataireJpa l where l.motifSuspension is null order by l.id",
            countQuery = "select count(l) from LocataireJpa l where l.motifSuspension is null")
    Page<UUID> actifs(Pageable page);

    @Query("select l.id from LocataireJpa l where l.profil.code = :code and l.motifSuspension is null")
    Optional<UUID> actifParCode(@Param("code") String code);

    @Query("select l.profil.code from LocataireJpa l where l.id = :id")
    Optional<String> code(@Param("id") UUID id);

    boolean existsByIdAndMotifSuspensionIsNull(UUID id);

    boolean existsByIdAndAdministrateurInitial(UUID id, String sujet);

    /** Motif nul : tenant réactivé. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update LocataireJpa l set l.motifSuspension = :motif, l.modifieLe = instant where l.id = :id")
    void definirSuspension(@Param("id") UUID id, @Param("motif") String motif);
}
