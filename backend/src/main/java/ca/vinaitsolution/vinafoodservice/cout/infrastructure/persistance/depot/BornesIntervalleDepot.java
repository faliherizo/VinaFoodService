package ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.jpa.BornesIntervalleJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Bornes d'intervalle du tenant (ADR 0009), filtrées explicitement par tenant ; l'écriture conditionnelle est dans l'adaptateur. */
public interface BornesIntervalleDepot extends Repository<BornesIntervalleJpa, BornesIntervalleJpa.Cle> {

    Optional<BornesIntervalleJpa> findByLocataireIdAndTypePlatId(UUID locataireId, UUID typePlatId);

    /** Une ligne par type de plat borné : bornée par le catalogue des types de plat du tenant. */
    List<BornesIntervalleJpa> findByLocataireId(UUID locataireId);
}
