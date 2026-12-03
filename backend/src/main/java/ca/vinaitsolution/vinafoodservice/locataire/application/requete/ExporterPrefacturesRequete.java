package ca.vinaitsolution.vinafoodservice.locataire.application.requete;

/** Export des préfactures validées d'une période, au format demandé (MT-10 c, règle 5). */
public record ExporterPrefacturesRequete(String periode, String format) {
}
