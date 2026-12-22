package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ParametresTarificationJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de tarification du tenant (ADR 0009), écrits sur la version lue (ADR 0040). */
public interface ParametresTarificationDepot extends Repository<ParametresTarificationJpa, UUID> {

    Optional<ParametresTarificationJpa> findByLocataireId(UUID locataireId);

    /** Premiers paramètres du tenant (version lue 0) : 0 ligne si une autre écriture les a déjà insérés. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresTarificationJpa (locataireId, seuilVariation, version, modifiePar, modifieLe)
            values (:#{#parametres.locataireId()}, :#{#parametres.seuilVariation()}, :#{#parametres.version()},
              :#{#parametres.modifiePar()}, :#{#parametres.modifieLe()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("parametres") ParametresTarificationJpa premiers);

    /** Écriture conditionnelle (ADR 0040) des seules colonnes permises au rôle applicatif : 0 ligne si la version lue est dépassée. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresTarificationJpa p set p.seuilVariation = :#{#parametres.seuilVariation()},
              p.version = :#{#parametres.version()}, p.modifiePar = :#{#parametres.modifiePar()},
              p.modifieLe = :#{#parametres.modifieLe()}
            where p.locataireId = :#{#parametres.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("parametres") ParametresTarificationJpa nouveaux, @Param("versionLue") long versionLue);
}
