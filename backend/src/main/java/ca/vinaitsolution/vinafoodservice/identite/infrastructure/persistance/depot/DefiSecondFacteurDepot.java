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

    @Modifying
    @Query(value = "DELETE FROM identite.defi_second_facteur WHERE locataire_id = :locataire AND empreinte = :empreinte",
            nativeQuery = true)
    int supprimer(@Param("locataire") UUID locataire, @Param("empreinte") String empreinte);

    /** Défis expirés ou épuisés du tenant, par lot borné (index {@code defi_second_facteur_expire_ix}). */
    @Modifying
    @Query(value = "DELETE FROM identite.defi_second_facteur WHERE ctid IN (SELECT ctid FROM identite.defi_second_facteur "
            + "WHERE locataire_id = :locataire AND (expire_le < :avant OR essais >= :essais) ORDER BY expire_le LIMIT :limite)",
            nativeQuery = true)
    int supprimerEchus(@Param("locataire") UUID locataire, @Param("avant") Instant avant, @Param("essais") int essais,
                       @Param("limite") int limite);
}
