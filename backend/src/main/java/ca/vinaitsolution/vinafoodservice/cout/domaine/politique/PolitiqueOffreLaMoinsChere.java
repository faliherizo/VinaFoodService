package ca.vinaitsolution.vinafoodservice.cout.domaine.politique;

import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * L'offre la moins chère par unité principale de la denrée ; à égalité, le plus petit identifiant de fournisseur, puis d'article, pour
 * que le même calcul rende toujours la même offre (ADR 0116).
 */
public class PolitiqueOffreLaMoinsChere implements PolitiqueOffreRetenue {

    private static final Comparator<Offre> ORDRE = Comparator.comparing(Offre::coutUnitaire)
            .thenComparing(offre -> offre.fournisseur().valeur())
            .thenComparing(offre -> offre.article().valeur());

    @Override
    public Optional<Offre> retenir(List<Offre> offres) {
        return offres.stream().min(ORDRE);
    }
}
