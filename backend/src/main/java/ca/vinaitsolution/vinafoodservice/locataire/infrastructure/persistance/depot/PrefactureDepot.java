package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.PrefactureJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Préfactures ; la portée plateforme est posée par l'adaptateur (ADR 0021). */
public interface PrefactureDepot extends JpaRepository<PrefactureJpa, UUID> {

    Optional<PrefactureJpa> findByLocataireFactureAndPeriode(UUID locataireFacture, String periode);

    List<PrefactureJpa> findByPeriodeOrderByCodeLocataireAsc(String periode, Limit limite);
}
