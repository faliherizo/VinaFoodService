import type { Denree, Reference, References } from "../catalogue/domaine/modele/Denree";

/** Données des tests du catalogue (VF-02), calquées sur la démonstration du tenant : mêmes denrées, mêmes articles. */

function reference(id: string, code: string, libelle: string, estEnVigueur = true): Reference {
  return { id, code, libelles: { "fr-CA": libelle, "en-CA": `${libelle} (en)` }, estEnVigueur };
}

export const PROTEINES = reference("c-pro", "PROTEINES", "Protéines");
export const LAITIERS = reference("c-lai", "LAITIERS", "Produits laitiers");
export const EPICERIE = reference("c-epi", "EPICERIE", "Épicerie");
export const ANCIENNE_CATEGORIE = reference("c-old", "ANCIENNE", "Ancienne catégorie", false);
export const KG = reference("u-kg", "KG", "kg");
export const LITRE = reference("u-l", "L", "l");
export const ML = reference("u-ml", "ML", "ml");
export const CAISSE = reference("u-caisse", "CAISSE", "Caisse");
export const LAIT_ALLERGENE = reference("a-lait", "LAIT", "Lait");
export const GLUTEN = reference("a-gluten", "GLUTEN", "Gluten");
export const OEUFS = reference("a-oeufs", "OEUFS", "Œufs", false);

export const REFERENCES_CATALOGUE: References = {
  categories: [PROTEINES, LAITIERS, EPICERIE, ANCIENNE_CATEGORIE],
  unites: [KG, LITRE, ML, CAISSE],
  allergenes: [LAIT_ALLERGENE, GLUTEN, OEUFS],
  fournisseurs: [{ id: "f-dist", code: "DIST-NORD", nom: "Distribution Nord" }, { id: "f-lait", code: "LAIT-QC", nom: "Laiterie Québec" }],
};

export const ID_POULET = "6b2e0d7c-0000-4000-8000-0000000002a1";

export const POULET: Denree = {
  id: ID_POULET, code: "PRO-0001", nom: "Poitrine de poulet désossée", categorieId: "c-pro", unitePrincipaleId: "u-kg", estActive: true,
  version: 3, allergenes: [],
  valeursNutritives: { base: "CENT_GRAMMES", portion: null, source: "Fichier canadien sur les éléments nutritifs (FCEN)", reference: "SANTE_CANADA",
    nutriments: [{ nutriment: "ENERGIE", quantite: 120, unite: "KCAL", pourcentageValeurQuotidienne: null },
      { nutriment: "LIPIDES", quantite: 1.5, unite: "G", pourcentageValeurQuotidienne: 2 },
      { nutriment: "PROTEINES", quantite: 22.5, unite: "G", pourcentageValeurQuotidienne: null }] },
  conversions: [],
  articles: [{ id: "art-44120", fournisseurId: "f-dist", codeProduit: "DN-44120", format: "Caisse de 4 × 4,5 kg", uniteCommandeId: "u-caisse",
    facteur: 18, estActif: true }],
};

export const LAIT: Denree = {
  id: "d-lait", code: "LAI-0002", nom: "Lait 2 %", categorieId: "c-lai", unitePrincipaleId: "u-l", estActive: true, version: 0,
  allergenes: [{ allergeneId: "a-lait", presence: "CONTIENT" }],
  valeursNutritives: { base: "PORTION", portion: { valeur: 250, uniteId: "u-ml" }, source: null, reference: "SANTE_CANADA",
    nutriments: [{ nutriment: "CALCIUM", quantite: 300, unite: "MG", pourcentageValeurQuotidienne: 23 }] },
  conversions: [{ uniteId: "u-ml", facteur: 0.001 }],
  articles: [{ id: "art-20410", fournisseurId: "f-lait", codeProduit: "DN-20410", format: "Caisse de 16 × 1 l", uniteCommandeId: "u-caisse",
    facteur: 16, estActif: true },
  { id: "art-old", fournisseurId: "f-dist", codeProduit: "DN-00001", format: "Ancien format", uniteCommandeId: "u-caisse",
    facteur: 12, estActif: false }],
};

export const FARINE: Denree = {
  id: "d-farine", code: "EPI-0003", nom: "Farine tout usage", categorieId: "c-epi", unitePrincipaleId: "u-kg", estActive: true, version: 0,
  allergenes: [{ allergeneId: "a-gluten", presence: "CONTIENT" }, { allergeneId: "a-lait", presence: "TRACES" }],
  valeursNutritives: null, conversions: [], articles: [],
};

export const BISCUITS: Denree = {
  id: "d-biscuits", code: "BOU-0004", nom: "Biscuits à l'avoine", categorieId: "c-old", unitePrincipaleId: "u-kg", estActive: false, version: 2,
  allergenes: [{ allergeneId: "a-oeufs", presence: "TRACES" }], valeursNutritives: null, conversions: [], articles: [],
};

export const DENREES_DEMO: readonly Denree[] = [POULET, LAIT, FARINE, BISCUITS];
