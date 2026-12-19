package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.List;

/**
 * Données d'un site téléchargées sur la tablette : site, validité, réceptions en cours, motifs de retour, prise en cours (VF-15) ;
 * lieux de stockage, journée de production, registre de congélation et denrées en stock pour les lots (VF-40). Un bloc que la
 * personne ne peut pas saisir est {@code null} (liste vide pour les lieux).
 */
public record PaquetSiteReponse(SitePaquetReponse site, ValiditePaquetReponse validite, List<ReceptionPaquetReponse> receptions,
                                List<MotifRetourPaquetReponse> motifsRetour, PrisePaquetReponse prise, List<LieuPaquetReponse> lieux,
                                JourneePaquetReponse production, CongelationPaquetReponse congelation,
                                List<DenreeLotPaquetReponse> denreesLot) {
}
