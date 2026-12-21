package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.CoutServiceJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Coûts des services servis du tenant, en ajout seul. */
public interface CoutServiceDepot extends Repository<CoutServiceJpa, CoutServiceJpa.Cle> {

    Optional<CoutServiceJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Un service, une imputation : 0 ligne si la demande est déjà chiffrée, même par un chiffrage simultané. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into CoutServiceJpa (locataireId, id, siteId, valeurSorties, forfaitParPersonne, personnes, montant, categorie, reference,
              etabliLe)
            values (:#{#cout.cle().locataireId()}, :#{#cout.cle().id()}, :#{#cout.siteId()}, :#{#cout.montants().valeurSorties()},
              :#{#cout.montants().forfaitParPersonne()}, :#{#cout.montants().personnes()}, :#{#cout.montants().montant()},
              :#{#cout.imputation().categorie()}, :#{#cout.imputation().reference()}, :#{#cout.imputation().etabliLe()})
            on conflict (locataireId, id) do nothing""")
    int consigner(@Param("cout") CoutServiceJpa cout);
}
