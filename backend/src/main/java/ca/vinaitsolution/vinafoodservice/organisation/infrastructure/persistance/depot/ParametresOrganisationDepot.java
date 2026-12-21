package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.ParametresOrganisationJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Clé = tenant ; la RLS reste le second rideau. */
public interface ParametresOrganisationDepot extends Repository<ParametresOrganisationJpa, UUID> {

    Optional<ParametresOrganisationJpa> findByLocataireId(UUID locataireId);

    /** Insère ou remplace la ligne du tenant en une instruction : deux premières désignations simultanées ne se heurtent pas. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into ParametresOrganisationJpa (locataireId, catalogueTypesSiteId, catalogueTypesLieuId) values (:locataire, :site, :lieux)
            on conflict (locataireId) do update set catalogueTypesSiteId = excluded.catalogueTypesSiteId,
              catalogueTypesLieuId = excluded.catalogueTypesLieuId, modifieLe = instant""")
    void enregistrer(@Param("locataire") UUID locataire, @Param("site") UUID site, @Param("lieux") UUID lieux);
}
