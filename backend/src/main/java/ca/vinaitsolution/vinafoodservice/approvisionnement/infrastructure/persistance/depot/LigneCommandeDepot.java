package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneCommandeJpa;
import org.springframework.data.repository.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Lignes d'une commande (au plus 500), filtrées explicitement par tenant (ADR 0009), par nom de denrée. */
public interface LigneCommandeDepot extends Repository<LigneCommandeJpa, LigneCommandeJpa.Cle> {

    List<LigneCommandeJpa> findByLocataireIdAndCommandeIdOrderByDenreeNomAscDenreeIdAsc(UUID locataireId, UUID commandeId);

    /** Articles attendus à la réception : lignes commandées au-delà du seuil (zéro), par nom. */
    List<LigneCommandeJpa> findByLocataireIdAndCommandeIdAndCommandeeGreaterThanOrderByDenreeNomAscDenreeIdAsc(UUID locataireId,
                                                                                                             UUID commandeId,
                                                                                                             BigDecimal seuil);
}
