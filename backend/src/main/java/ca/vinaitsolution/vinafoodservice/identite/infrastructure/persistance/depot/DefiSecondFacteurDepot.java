package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.DefiSecondFacteurJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Défis du second facteur en cours (ADR 0045). */
public interface DefiSecondFacteurDepot extends Repository<DefiSecondFacteurJpa, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DefiSecondFacteurJpa> findVerrouilleByLocataireIdAndEmpreinte(UUID locataireId, String empreinte);

    @Modifying(flushAutomatically = true)
    @Query("delete from DefiSecondFacteurJpa d where d.locataireId = :locataire and d.empreinte = :empreinte")
    int supprimer(@Param("locataire") UUID locataire, @Param("empreinte") String empreinte);

    /** Défis expirés ou épuisés du tenant, par lot borné, les plus anciens d'abord (index {@code defi_second_facteur_expire_ix}). */
    @Modifying(flushAutomatically = true)
    @Query("""
            delete from DefiSecondFacteurJpa d where d.locataireId = :locataire and d.empreinte in (
              select e.empreinte from DefiSecondFacteurJpa e where e.locataireId = :locataire and (e.expireLe < :avant or e.essais >= :essais)
              order by e.expireLe limit :limite)""")
    int supprimerEchus(@Param("locataire") UUID locataire, @Param("avant") Instant avant, @Param("essais") int essais,
                       @Param("limite") int limite);
}
