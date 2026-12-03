package ca.vinaitsolution.vinafoodservice.identite.domaine.politique;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;

import java.util.Collection;
import java.util.Optional;

/**
 * Le second facteur est-il exigé (DV-4.17, EF-33, ADR 0045) ? Oui hors des plages internes de l'organisme ; oui aussi quand aucune
 * plage n'est déclarée ou que l'adresse source est illisible (refus par défaut) ; non depuis une plage interne.
 */
public final class PolitiqueSecondFacteur {

    private PolitiqueSecondFacteur() {
    }

    public static boolean estExige(Optional<AdresseReseau> origine, Collection<PlageReseauInterne> internes) {
        return origine.filter(adresse -> internes.stream().anyMatch(interne -> interne.plage().contient(adresse))).isEmpty();
    }
}
