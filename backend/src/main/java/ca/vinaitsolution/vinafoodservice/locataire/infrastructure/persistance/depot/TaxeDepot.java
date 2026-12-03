package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.TaxeJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Taxes de la plateforme ; la portée plateforme est posée par l'adaptateur (ADR 0021). */
public interface TaxeDepot extends JpaRepository<TaxeJpa, UUID> {

    List<TaxeJpa> findAllByOrderByOrdreAscCodeAsc(Limit limite);
}
