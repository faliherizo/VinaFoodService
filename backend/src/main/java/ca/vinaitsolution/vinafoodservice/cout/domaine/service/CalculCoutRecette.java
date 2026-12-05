package ca.vinaitsolution.vinafoodservice.cout.domaine.service;

import ca.vinaitsolution.vinafoodservice.cout.domaine.politique.PolitiqueOffreRetenue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CoutLigne;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.LigneACouter;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Chiffre une recette (EF-08, EF-10) : chaque ligne prend l'offre que la politique retient parmi celles de sa denrée au site. */
public class CalculCoutRecette {

    private final PolitiqueOffreRetenue politique;

    public CalculCoutRecette(PolitiqueOffreRetenue politique) {
        this.politique = Objects.requireNonNull(politique, "politique");
    }

    public CoutRecette chiffrer(int portionsBase, List<LigneACouter> lignes, Map<DenreeId, List<Offre>> offres) {
        return new CoutRecette(portionsBase, lignes.stream()
                .map(ligne -> new CoutLigne(ligne, politique.retenir(offres.getOrDefault(ligne.denree(), List.of())))).toList());
    }
}
