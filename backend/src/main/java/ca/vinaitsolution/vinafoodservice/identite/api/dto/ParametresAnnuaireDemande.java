package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Annuaire de l'organisme saisi par l'administrateur ; aucun secret (celui du compte de service est au coffre). */
public record ParametresAnnuaireDemande(boolean estActif, String url, String baseRecherche, String attributIdentifiant, String baseGroupes,
                                        String compteService, String certificatAutorite) {
}
