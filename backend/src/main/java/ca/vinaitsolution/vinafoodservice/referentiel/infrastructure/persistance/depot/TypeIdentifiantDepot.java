package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.TypeIdentifiantJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Types d'identifiant du tenant (ADR 0189) : chaque requête porte le tenant ; la RLS reste le second rideau. */
public interface TypeIdentifiantDepot extends Repository<TypeIdentifiantJpa, CatalogueJpa.Cle> {

    Optional<TypeIdentifiantJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Types du tenant par code, actifs seulement ou tous, bornés par l'appelant. */
    @Query("""
            select t from TypeIdentifiantJpa t where t.locataireId = :locataire and (t.estActif = true or :actifsSeulement = false)
            order by t.code""")
    List<TypeIdentifiantJpa> lister(@Param("locataire") UUID locataire, @Param("actifsSeulement") boolean actifsSeulement, Limit limite);

    /** Activation et sa justification ; la définition du type ne change jamais. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TypeIdentifiantJpa t set t.estActif = :#{#type.usage().estActif()},
              t.justificationActivation = :#{#type.usage().justificationActivation()}
            where t.locataireId = :#{#type.cle().locataireId()} and t.id = :#{#type.cle().id()}""")
    int modifierActivation(@Param("type") TypeIdentifiantJpa type);
}
