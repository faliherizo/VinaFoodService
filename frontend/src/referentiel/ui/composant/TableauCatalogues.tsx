import { useTranslation } from "react-i18next";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Catalogue } from "../../domaine/modele/Catalogue";

interface Proprietes {
  readonly catalogues: readonly Catalogue[];
  readonly onModifier: (catalogue: Catalogue) => void;
  readonly onValeurs: (catalogue: Catalogue) => void;
  readonly onCorrespondances: (catalogue: Catalogue) => void;
}

/** Catalogues du tenant ; chaque action nomme le catalogue visé (noms accessibles distincts). */
export function TableauCatalogues({ catalogues, onModifier, onValeurs, onCorrespondances }: Proprietes) {
  const { t, i18n } = useTranslation();
  const liste = useListePaginee(catalogues, (catalogue) => `${catalogue.code} ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`);
  return (
    <NavigationListe liste={liste} total={catalogues.length}>
      <table>
      <thead>
        <tr>
          <th scope="col">{t("referentiel.catalogues.colonne.catalogue")}</th>
          <th scope="col">{t("referentiel.catalogues.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {liste.visibles.map((catalogue) => (
          <tr key={catalogue.id}>
            <td>{`${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`}</td>
            <td>
              <div className="actions">
                <button type="button" onClick={() => onModifier(catalogue)}>
                  {t("referentiel.catalogues.action.modifier", { code: catalogue.code })}
                </button>
                <button type="button" onClick={() => onValeurs(catalogue)}>
                  {t("referentiel.catalogues.action.valeurs", { code: catalogue.code })}
                </button>
                <button type="button" onClick={() => onCorrespondances(catalogue)}>
                  {t("referentiel.catalogues.action.correspondances", { code: catalogue.code })}
                </button>
              </div>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
    </NavigationListe>
  );
}
