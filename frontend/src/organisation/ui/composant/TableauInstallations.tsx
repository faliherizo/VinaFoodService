import { useTranslation } from "react-i18next";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { peutEtreFermee, type Installation, type TypeInstallation } from "../../domaine/modele/Installation";

interface Proprietes {
  readonly installations: readonly Installation[];
  readonly types: readonly TypeInstallation[];
  readonly onUnites: (installation: Installation) => void;
  readonly onFermer: (installation: Installation) => void;
}

interface ProprietesLigne extends Omit<Proprietes, "installations"> {
  readonly installation: Installation;
}

/** Une installation : type traduit (ou « Aucun type »), période, état et actions nommant l'installation visée. */
function LigneInstallation({ installation, types, onUnites, onFermer }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const type = types.find((candidat) => candidat.id === installation.typeId);
  return (
    <tr>
      <td>{`${installation.code} — ${installation.nom}`}</td>
      <td>{type === undefined ? t("organisation.type.aucun") : libelleTraduit(type.libelles, i18n.language, type.code)}</td>
      <td>
        {installation.activeAu === null
          ? t("organisation.periode.depuis", { debut: installation.activeDu })
          : t("organisation.periode.bornee", { debut: installation.activeDu, fin: installation.activeAu })}
      </td>
      <td>{t(installation.estActive ? "organisation.etat.active" : "organisation.etat.inactive")}</td>
      <td>
        <div className="actions">
          <button type="button" onClick={() => onUnites(installation)}>
            {t("organisation.action.unites", { code: installation.code })}
          </button>
          {peutEtreFermee(installation) && (
            <button type="button" onClick={() => onFermer(installation)}>
              {t("organisation.action.fermer", { code: installation.code })}
            </button>
          )}
        </div>
      </td>
    </tr>
  );
}

/** Installations du tenant ; chaque action nomme l'installation visée (noms accessibles distincts). */
export function TableauInstallations({ installations, ...actions }: Proprietes) {
  const { t } = useTranslation();
  const liste = useListePaginee(installations, (installation) => `${installation.code} ${installation.nom}`);
  return (
    <NavigationListe liste={liste} total={installations.length}>
      <table>
      <thead>
        <tr>
          <th scope="col">{t("organisation.colonne.installation")}</th>
          <th scope="col">{t("organisation.colonne.type")}</th>
          <th scope="col">{t("organisation.colonne.periode")}</th>
          <th scope="col">{t("organisation.colonne.etat")}</th>
          <th scope="col">{t("organisation.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {liste.visibles.map((installation) => <LigneInstallation key={installation.id} installation={installation} {...actions} />)}
      </tbody>
    </table>
    </NavigationListe>
  );
}
