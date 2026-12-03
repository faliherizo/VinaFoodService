package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Définit (crée ou remplace) le complément d'aide d'un écran (MT-11, règle 4). */
public record DefinirComplementAideCommande(LocataireId locataire, String cle, Map<String, List<SaisieBloc>> blocs, Acteur auteur) {

    public DefinirComplementAideCommande {
        blocs = Map.copyOf(blocs);
    }

    /** Bloc saisi : type ({@code PARAGRAPHE} ou {@code LIEN}) et ses champs ; absents : refusés par champ. */
    public record SaisieBloc(Optional<String> type, Optional<String> texte, Optional<String> libelle, Optional<String> adresse) {
    }
}
