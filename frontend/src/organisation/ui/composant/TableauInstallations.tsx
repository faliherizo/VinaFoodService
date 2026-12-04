import { useTranslation } from "react-i18next";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { peutEtreFermee, peutEtreModifiee, type Installation, type Region, type TypeStructure } from "../../domaine/modele/Installation";

interface Proprietes {
  readonly installations: readonly Installation[];
  readonly types: readonly TypeStructure[];
  readonly regions: readonly Region[];
  readonly onModifier: (installation: Installation) => void;
  readonly onLieux: (installation: Installation) => void;
  readonly onFermer: (installation: Installation) => void;
}

interface ProprietesLigne extends Omit<Proprietes, "installations"> {
  readonly installation: Installation;
}

/** Région (ou « Hors région »), fuseau et capacité (ou « non précisée ») du site, un élément par ligne. */
function Implantation({ installation, regions }: Pick<ProprietesLigne, "installation" | "regions">) {
  const { t } = useTranslation();
  const region = regions.find((candidate) => candidate.id === installation.regionId);
  return (
    <>
      {region === undefined
        ? t("organisation.implantation.sansRegion")
        : t("organisation.regions.element", { code: region.code, nom: region.nom })}
      <br />
      {installation.fuseau}
      <br />
      {installation.capacite === null
        ? t("organisation.implantation.sansCapacite")
        : t("organisation.implantation.capacite", { capacite: installation.capacite })}
    </>
  );
}

/** Un site : type traduit (ou « Aucun type »), implantation, période, état et actions nommant le site visé. */
function LigneInstallation({ installation, types, regions, onModifier, onLieux, onFermer }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const type = types.find((candidat) => candidat.id === installation.typeId);
  return (
    <tr>
      <td>{`${installation.code} — ${installation.nom}`}</td>
      <td>{type === undefined ? t("organisation.type.aucun") : libelleTraduit(type.libelles, i18n.language, type.code)}</td>
      <td><Implantation installation={installation} regions={regions} /></td>
      <td>
        {installation.activeAu === null
          ? t("organisation.periode.depuis", { debut: installation.activeDu })
          : t("organisation.periode.bornee", { debut: installation.activeDu, fin: installation.activeAu })}
      </td>
      <td>{t(installation.estActive ? "organisation.etat.active" : "organisation.etat.inactive")}</td>
      <td>
        <div className="actions">
          {peutEtreModifiee(installation) && (
            <button type="button" aria-label={t("organisation.action.modifier", { code: installation.code })}
              onClick={() => onModifier(installation)}>
              {t("organisation.action.modifierCourt")}
            </button>
          )}
          <button type="button" aria-label={t("organisation.action.lieux", { code: installation.code })} onClick={() => onLieux(installation)}>
            {t("organisation.action.lieuxCourt")}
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

/** Sites du tenant ; chaque action nomme le site visé (noms accessibles distincts). */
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
            <th scope="col">{t("organisation.colonne.implantation")}</th>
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
