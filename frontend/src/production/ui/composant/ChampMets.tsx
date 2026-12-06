import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useMetsProduction } from "../../application/cas-utilisation/useProduction";
import type { Mets, PageListe } from "../../domaine/modele/Production";

interface Proprietes {
  readonly libelle: string;
  /** Nom du champ soumis et chemin de son erreur. */
  readonly nom: string;
  readonly erreur: unknown;
  readonly choisi: Mets | null;
  readonly onChoisir: (mets: Mets | null) => void;
}

/** Le mets choisi reste proposé même s'il n'est pas sur la page affichée. */
function avecChoisi(elements: readonly Mets[], choisi: Mets | null): readonly Mets[] {
  return choisi === null || elements.some((element) => element.id === choisi.id) ? elements : [choisi, ...elements];
}

function PagesDuBottin({ page, onChanger }: { readonly page: PageListe<Mets> | undefined; readonly onChanger: (page: number) => void }) {
  if (page === undefined || page.totalPages <= 1) return null;
  return <Pagination page={page.page} totalPages={page.totalPages} onChanger={onChanger} />;
}

/** Mets du bottin, une page à la fois ; le mets choisi reste proposé quand on change de page. */
export function ChampMets({ libelle, nom, erreur, choisi, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [page, setPage] = useState(1);
  const mets = useMetsProduction(page);
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
  const options = avecChoisi(mets.data?.elements ?? [], choisi);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <select id={id} name={nom} value={choisi?.id ?? ""} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? undefined : `${id}-erreur`}
        onChange={(evenement) => onChoisir(options.find((element) => element.id === evenement.target.value) ?? null)}>
        <option value="">{t("production.mets.choisir")}</option>
        {options.map((element) => <option key={element.id} value={element.id}>{element.nom}</option>)}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      {mets.isError && <AlerteErreur erreur={mets.error} />}
      <PagesDuBottin page={mets.data} onChanger={setPage} />
    </div>
  );
}
