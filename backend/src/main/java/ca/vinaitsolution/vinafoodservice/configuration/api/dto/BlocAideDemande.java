package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

/** Bloc saisi : {@code PARAGRAPHE} (texte) ou {@code LIEN} (libellé, adresse {@code https://} ou chemin interne). */
public record BlocAideDemande(String type, String texte, String libelle, String adresse) {
}
