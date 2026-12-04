import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import { rotation, type Contingent, type Site } from "../../domaine/modele/Contingent";

interface Proprietes {
  readonly contingents: readonly Contingent[];
  readonly sites: readonly Site[];
  /** Absent sans `prevision.ecrire` : l'ajout d'une cédule n'est pas proposé. */
  readonly onAjouterCedule?: ((contingent: Contingent) => void) | undefined;
}

interface ProprietesLigne extends Omit<Proprietes, "contingents"> {
  readonly contingent: Contingent;
}

/** Cédules du contingent : site (son code, à défaut l'identifiant), rotation et première arrivée ; « Aucune cédule » sinon. */
function Cedules({ contingent, sites }: Pick<ProprietesLigne, "contingent" | "sites">) {
  const { t, i18n } = useTranslation();
  if (contingent.cedules.length === 0) return <>{t("prevision.cedule.aucune")}</>;
  const nomSite = (siteId: string) => {
    const site = sites.find((candidat) => candidat.id === siteId);
    return site === undefined ? siteId : `${site.code} — ${site.nom}`;
  };
  return (
    <ul aria-label={t("prevision.cedule.liste", { nom: contingent.nom })}>
      {contingent.cedules.map((cedule) => (
        <li key={cedule.id}>
          {t("prevision.cedule.element", { site: nomSite(cedule.siteId), rotation: rotation(cedule), premiereArrivee: formaterDateCivile(cedule.premiereArrivee, i18n.language) })}
        </li>
      ))}
    </ul>
  );
}

function LigneContingent({ contingent, sites, onAjouterCedule }: ProprietesLigne) {
  const { t } = useTranslation();
  return (
    <tr>
      <td>{contingent.nom}</td>
      <td>{t("prevision.effectif", { effectif: contingent.effectif })}</td>
      <td><Cedules contingent={contingent} sites={sites} /></td>
      {onAjouterCedule !== undefined && (
        <td>
          <button type="button" onClick={() => onAjouterCedule(contingent)}>{t("prevision.action.cedule", { nom: contingent.nom })}</button>
        </td>
      )}
    </tr>
  );
}

/** Contingents du tenant ; chaque action nomme le contingent visé (noms accessibles distincts). */
export function TableauContingents({ contingents, sites, onAjouterCedule }: Proprietes) {
  const { t } = useTranslation();
  const liste = useListePaginee(contingents, (contingent) => contingent.nom);
  return (
    <NavigationListe liste={liste} total={contingents.length}>
      <table>
        <thead>
          <tr>
            <th scope="col">{t("prevision.colonne.contingent")}</th>
            <th scope="col">{t("prevision.colonne.effectif")}</th>
            <th scope="col">{t("prevision.colonne.cedules")}</th>
            {onAjouterCedule !== undefined && <th scope="col">{t("prevision.colonne.actions")}</th>}
          </tr>
        </thead>
        <tbody>
          {liste.visibles.map((contingent) => (
            <LigneContingent key={contingent.id} contingent={contingent} sites={sites} onAjouterCedule={onAjouterCedule} />
          ))}
        </tbody>
      </table>
    </NavigationListe>
  );
}
