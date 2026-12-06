package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** L'article au plus bas prix par unité principale ; à prix égal, le plus petit code produit (choix stable). */
public class PolitiqueOffreLaMoinsChere implements PolitiqueOffreRetenue {

    private static final Comparator<OffreFournisseur> ORDRE = Comparator.comparing(OffreFournisseur::prixUnitaire)
            .thenComparing(offre -> offre.conditionnement().codeProduit());

    @Override
    public Optional<OffreFournisseur> retenir(List<OffreFournisseur> offres) {
        return offres.stream().min(ORDRE);
    }
}
