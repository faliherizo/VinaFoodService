package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.ValeurCatalogueJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Valeurs des catalogues du tenant (ADR 0189). */
public interface ValeurCatalogueDepot extends Repository<ValeurCatalogueJpa, CatalogueJpa.Cle> {

    Optional<ValeurCatalogueJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Présentation, fin d'effet et suspension ; ni le catalogue, ni le code, ni le début d'effet ne changent. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ValeurCatalogueJpa v set v.libelles = :#{#valeur.presentation().libelles()},
              v.ordre = :#{#valeur.presentation().ordre()}, v.effetAu = :#{#valeur.effet().effetAu()},
              v.estSuspendue = :#{#valeur.effet().estSuspendue()}
            where v.locataireId = :#{#valeur.cle().locataireId()} and v.id = :#{#valeur.cle().id()}""")
    int modifier(@Param("valeur") ValeurCatalogueJpa valeur);
}
