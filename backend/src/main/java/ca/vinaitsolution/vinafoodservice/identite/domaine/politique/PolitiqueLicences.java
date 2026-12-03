package ca.vinaitsolution.vinafoodservice.identite.domaine.politique;

import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlafondLicencesAtteint;

import java.util.Optional;

/** Licences nommées (MT-10 b, règle 5) : un utilisateur actif de plus n'est admis que sous le plafond de l'offre, s'il en existe un. */
public final class PolitiqueLicences {

    private PolitiqueLicences() {
    }

    public static void verifierPlace(Optional<Integer> plafond, long actives) {
        if (plafond.filter(valeur -> actives >= valeur).isPresent()) {
            throw new PlafondLicencesAtteint();
        }
    }
}
