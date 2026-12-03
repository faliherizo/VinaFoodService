import { useTranslation } from "react-i18next";
import type { Correspondance } from "../../domaine/modele/Catalogue";
import { PeriodeEffet } from "./PeriodeEffet";

interface Proprietes {
  readonly correspondances: readonly Correspondance[];
}

/** Correspondances d'un catalogue, remplacées comprises (historique). */
export function TableauCorrespondances({ correspondances }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("referentiel.correspondances.colonne.origine")}</th>
          <th scope="col">{t("referentiel.correspondances.colonne.valeur")}</th>
          <th scope="col">{t("referentiel.correspondances.colonne.periode")}</th>
          <th scope="col">{t("referentiel.correspondances.colonne.etat")}</th>
        </tr>
      </thead>
      <tbody>
        {correspondances.map((correspondance) => (
          <tr key={correspondance.id}>
            <td>{`${correspondance.systemeSource} : ${correspondance.codeSource}`}</td>
            <td>{correspondance.codeValeur}</td>
            <td><PeriodeEffet effetDu={correspondance.effetDu} effetAu={correspondance.effetAu} /></td>
            <td>{t(correspondance.estEnVigueur ? "referentiel.etat.enVigueur" : "referentiel.etat.horsVigueur")}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
