package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LotTransfertJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Parts de lots des lignes d'un transfert, dans l'ordre des lignes puis de la sortie (VF-58, ADR 0009). */
public interface LotTransfertDepot extends Repository<LotTransfertJpa, LotTransfertJpa.Cle> {

    List<LotTransfertJpa> findByLocataireIdAndTransfertIdOrderByRangAscOrdreAsc(UUID locataireId, UUID transfertId);
}
