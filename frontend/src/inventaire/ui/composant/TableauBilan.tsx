import { useTranslation } from "react-i18next";
import type { LigneBilan, QuantiteValeur, Reference } from "../../domaine/modele/Inventaire";
import { useFormatMontant } from "./useFormatMontant";
import { useQuantiteAvecUnite } from "./useLibelles";

interface Proprietes {
  readonly lignes: readonly LigneBilan[];
  readonly unites: readonly Reference[];
}

const COLONNES = ["entrees", "utilisations", "corrections"] as const;

/** Quantité et valeur appariées (EF-35), sur deux lignes. */
function Cellule({ mesure, uniteId, unites }: { readonly mesure: QuantiteValeur; readonly uniteId: string; readonly unites: readonly Reference[] }) {
  const montant = useFormatMontant();
  const quantite = useQuantiteAvecUnite(unites);
  return (
    <>
      <span className="detail-quantite">{quantite(mesure.quantite, uniteId)}</span>
      <span className="detail-quantite">{montant(mesure.valeur)}</span>
    </>
  );
}

/** Bilan de la période par denrée : quantités entrées, utilisées et corrigées, chacune avec sa valeur monétaire (EF-35). */
export function TableauBilan({ lignes, unites }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-inventaire">
      <caption>{t("inventaire.bilan.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("inventaire.bilan.denree")}</th>
          {COLONNES.map((colonne) => <th key={colonne} scope="col" className="nombre">{t(`inventaire.bilan.${colonne}`)}</th>)}
        </tr>
      </thead>
      <tbody>
        {lignes.map((ligne) => (
          <tr key={ligne.denreeId}>
            <th scope="row">{ligne.nom}</th>
            {COLONNES.map((colonne) => (
              <td key={colonne} className="nombre" data-libelle={t(`inventaire.bilan.${colonne}`)}>
                <Cellule mesure={ligne[colonne]} uniteId={ligne.unitePrincipaleId} unites={unites} />
              </td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
