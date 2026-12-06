package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.List;

/** Données d'un site téléchargées sur la tablette : site, validité, réceptions en cours, motifs de retour, prise en cours. */
public record PaquetSiteReponse(SitePaquetReponse site, ValiditePaquetReponse validite, List<ReceptionPaquetReponse> receptions,
                                List<MotifRetourPaquetReponse> motifsRetour, PrisePaquetReponse prise) {
}
