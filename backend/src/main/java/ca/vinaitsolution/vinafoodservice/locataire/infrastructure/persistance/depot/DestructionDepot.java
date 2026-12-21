package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.LocataireJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Demande et attestation de destruction du registre (ADR 0017), en JSON ; portée plateforme posée par l'adaptateur. */
public interface DestructionDepot extends Repository<LocataireJpa, UUID> {

    @Query("select l.destruction from LocataireJpa l where l.id = :id and l.destruction is not null")
    Optional<String> document(@Param("id") UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update LocataireJpa l set l.destruction = :document, l.modifieLe = instant where l.id = :id")
    void enregistrer(@Param("id") UUID id, @Param("document") String document);
}
