package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stock théorique d'un site par denrée, dans son unité principale (VF-11) ; une denrée absente compte pour zéro. Port implémenté par
 * l'inventaire lui-même (ADR 0152) : le menu ne peut pas dépendre de l'inventaire sans cycle entre modules.
 */
public interface StocksMenu {

    @LectureComposeeBornee(borne = "les denrées des mets simulés : au plus 6 000")
    /** @param site identifiant du site, tel que l'inventaire le publie */
    Map<UUID, BigDecimal> stocks(LocataireId locataire, String site, Set<UUID> denrees);
}
