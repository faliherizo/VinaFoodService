package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Annuaire de l'organisme : jamais le secret du compte de service, seulement s'il est fourni au coffre. */
public record ParametresAnnuaireReponse(boolean estActif, String url, String baseRecherche, String attributIdentifiant, String baseGroupes, String compteService,
                                        String certificatAutorite, boolean secretServiceConfigure, long version) {
}
