package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;

import java.util.List;
import java.util.Objects;

/** Décision du chef sur une demande : accepter (avec une proposition), refuser ou demander une précision (avec un message). */
public record DeciderDemandeCommande(LocataireId locataire, Acteur chef, DemandeId demande, Saisie saisie) {

    /** Décision, message au résident et proposition, tels que saisis. */
    public record Saisie(String decision, String message, List<ArticleSaisiCommande> proposition) {

        public Saisie {
            proposition = proposition == null ? List.of() : List.copyOf(proposition);
        }
    }

    public DeciderDemandeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(chef, "chef");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(saisie, "saisie");
    }
}
