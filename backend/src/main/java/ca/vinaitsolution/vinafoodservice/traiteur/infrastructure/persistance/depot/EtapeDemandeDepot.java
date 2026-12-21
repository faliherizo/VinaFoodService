package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.EtapeDemandeJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Journal d'une demande (au plus 50 étapes, contrainte de la base), dans l'ordre. */
public interface EtapeDemandeDepot extends Repository<EtapeDemandeJpa, EtapeDemandeJpa.Cle> {

    List<EtapeDemandeJpa> findFirst50ByLocataireIdAndDemandeIdOrderByRangAsc(UUID locataireId, UUID demandeId);
}
