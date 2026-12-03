package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.EntreeJournalConfigurationJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface EntreeJournalConfigurationDepot extends JpaRepository<EntreeJournalConfigurationJpa, EntreeJournalConfigurationJpa.Cle> {

    @Query("SELECT COALESCE(MAX(e.version), 0) FROM EntreeJournalConfigurationJpa e WHERE e.cle.locataireId = :locataire "
            + "AND e.famille = :famille AND e.objet = :objet")
    int derniereVersion(@Param("locataire") UUID locataire, @Param("famille") String famille, @Param("objet") String objet);
}
