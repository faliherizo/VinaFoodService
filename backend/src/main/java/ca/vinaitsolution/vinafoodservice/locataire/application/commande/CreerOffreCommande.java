package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import java.util.List;

/** Ajout d'une offre au catalogue de la plateforme (MT-10 b, CA-1). */
public record CreerOffreCommande(String code, ContenuOffre contenu) {

    /** Contenu modifiable d'une offre, tel que saisi dans la console (MT-10 b) ; plafond absent : aucune limite. */
    public record ContenuOffre(String nom, List<String> modulesInclus, List<String> modulesOptionnels, Integer licencesIncluses,
                               Integer plafondLicences) {

        public ContenuOffre {
            modulesInclus = codes(modulesInclus);
            modulesOptionnels = codes(modulesOptionnels);
        }

        /** Liste absente : vide ; code absent : vide, donc refusé à la validation plutôt qu'en erreur technique. */
        private static List<String> codes(List<String> valeurs) {
            return valeurs == null ? List.of() : valeurs.stream().map(code -> code == null ? "" : code.strip()).toList();
        }
    }
}
