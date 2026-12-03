package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.JournalAccesJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.UUID;

/** Journal des accès : lecture seulement ici ; l'ajout passe par l'adaptateur (aucune modification ni suppression). */
public interface JournalAccesDepot extends Repository<JournalAccesJpa, UUID> {

    Page<JournalAccesJpa> findByLocataireIdOrderByHorodatageDescIdAsc(UUID locataireId, Pageable page);
}
