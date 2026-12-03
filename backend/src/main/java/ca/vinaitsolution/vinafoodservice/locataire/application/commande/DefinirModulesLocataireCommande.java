package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

/** Modules à désactiver pour un tenant ; tous les autres sont actifs (MT-10 a). */
public record DefinirModulesLocataireCommande(LocataireId locataire, List<String> inactifs) {

    public DefinirModulesLocataireCommande {
        inactifs = inactifs == null ? List.of() : List.copyOf(inactifs);
    }
}
