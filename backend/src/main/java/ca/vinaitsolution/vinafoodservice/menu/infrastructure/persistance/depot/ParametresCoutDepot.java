package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ParametresCoutJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Paramètres du coût par convive du tenant, filtrés explicitement par tenant (ADR 0009) ; écrits sur la version lue (ADR 0040). */
public interface ParametresCoutDepot extends Repository<ParametresCoutJpa, UUID> {

    Optional<ParametresCoutJpa> findByLocataireId(UUID locataireId);

    /** Premiers paramètres du tenant : 0 ligne si une écriture concurrente les a déjà insérés. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresCoutJpa (locataireId, strategie, version, modifiePar, modifieLe)
            values (:#{#parametres.locataireId()}, :#{#parametres.strategie()}, :#{#parametres.version()}, :#{#parametres.modifiePar()},
              :#{#parametres.modifieLe()})
            on conflict (locataireId) do nothing""")
    int inserer(@Param("parametres") ParametresCoutJpa parametres);

    /** 0 ligne si une autre écriture a dépassé la version lue. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresCoutJpa p set p.strategie = :#{#parametres.strategie()}, p.version = :#{#parametres.version()},
              p.modifiePar = :#{#parametres.modifiePar()}, p.modifieLe = :#{#parametres.modifieLe()}
            where p.locataireId = :#{#parametres.locataireId()} and p.version = :versionLue""")
    int mettreAJour(@Param("parametres") ParametresCoutJpa parametres, @Param("versionLue") long versionLue);
}
