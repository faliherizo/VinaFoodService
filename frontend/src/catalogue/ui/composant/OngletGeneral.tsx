import { useTranslation } from "react-i18next";
import type { Denree, References } from "../../domaine/modele/Denree";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
}

/** Onglet « Général » : code, nom, catégorie, unité principale et état. */
export function OngletGeneral({ denree, references }: Proprietes) {
  const { t, i18n } = useTranslation();
  const lignes: readonly [string, string][] = [
    [t("catalogue.champ.code"), denree.code],
    [t("catalogue.champ.nom"), denree.nom],
    [t("catalogue.champ.categorie"), libelleReference(references.categories, denree.categorieId, i18n.language)],
    [t("catalogue.champ.unitePrincipale"), libelleReference(references.unites, denree.unitePrincipaleId, i18n.language)],
    [t("catalogue.champ.etat"), t(denree.estActive ? "catalogue.etat.active" : "catalogue.etat.retiree")],
  ];
  return (
    <dl className="fiche-generale">
      {lignes.map(([terme, definition]) => (
        <div key={terme}>
          <dt>{terme}</dt>
          <dd>{definition}</dd>
        </div>
      ))}
    </dl>
  );
}
