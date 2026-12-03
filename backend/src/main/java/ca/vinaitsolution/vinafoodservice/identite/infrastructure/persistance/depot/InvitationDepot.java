package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.InvitationJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface InvitationDepot extends JpaRepository<InvitationJpa, String> {

    Optional<InvitationJpa> findByLocataireIdAndEmpreinte(UUID locataireId, String empreinte);

    /** Une seule suppression réussit, même en concurrence : le nombre de lignes tranche. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM InvitationJpa i WHERE i.locataireId = :locataire AND i.empreinte = :empreinte")
    int consommer(UUID locataire, String empreinte);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM InvitationJpa i WHERE i.locataireId = :locataire AND i.utilisateurId = :utilisateur")
    void retirerDuCompte(UUID locataire, UUID utilisateur);
}
