import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useCycles } from "../../application/cas-utilisation/useCycles";
import { useSites } from "../../application/cas-utilisation/useReferencesMenu";
import type { CycleResume, Site } from "../../domaine/modele/Cycle";
import { TableauCycles } from "../composant/TableauCycles";
import { ModaleCalendrier } from "../modale/ModaleCalendrier";
import { ModaleJourneesException } from "../modale/ModaleJourneesException";
import { ModaleNouveauCycle } from "../modale/ModaleNouveauCycle";

type Modale =
  | { readonly nature: "creation" }
  | { readonly nature: "exceptions"; readonly cycle: CycleResume }
  | { readonly nature: "calendrier"; readonly cycle: CycleResume };

interface Proprietes {
  /** `menu.ecrire` : création d'un cycle et journées d'exception modifiables (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
}

interface ProprietesModale {
  readonly modale: Modale;
  readonly sites: readonly Site[];
  readonly peutEcrire: boolean;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois ; la démonter la ferme. */
function ModaleCourante({ modale, sites, peutEcrire, onFermer }: ProprietesModale) {
  switch (modale.nature) {
    case "creation":
      return <ModaleNouveauCycle sites={sites} onFermer={onFermer} />;
    case "exceptions":
      return <ModaleJourneesException cycle={modale.cycle} peutEcrire={peutEcrire} onFermer={onFermer} />;
    case "calendrier":
      return <ModaleCalendrier cycle={modale.cycle} onFermer={onFermer} />;
  }
}

interface ProprietesListe {
  readonly siteId: string;
  readonly sites: readonly Site[];
  readonly onOuvrir: (modale: Modale) => void;
}

/** États de la liste : chargement, erreur annoncée, liste vide, page de cycles. */
function ListeCycles({ siteId, sites, onOuvrir }: ProprietesListe) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const cycles = useCycles(siteId, page);
  if (cycles.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (cycles.isError) return <AlerteErreur erreur={cycles.error} />;
  if (cycles.data.elements.length === 0) return <p>{t("menu.aucun")}</p>;
  return (
    <>
      <TableauCycles cycles={cycles.data.elements} sites={sites} onExceptions={(cycle) => onOuvrir({ nature: "exceptions", cycle })}
        onCalendrier={(cycle) => onOuvrir({ nature: "calendrier", cycle })} />
      <Pagination page={cycles.data.page} totalPages={cycles.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Cycles de menus des sites, calés sur les cédules, et leurs journées d'exception (VF-07b, EF-17, EF-19). */
export function PageCycles({ peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const idFiltre = useId();
  const [modale, setModale] = useState<Modale | null>(null);
  const [siteId, setSiteId] = useState("");
  const sites = useSites().data ?? [];
  return (
    <main>
      <h1>{t("menu.titre")}</h1>
      <p>{t("menu.explication")}</p>
      <div className="champ">
        <label htmlFor={idFiltre}>{t("menu.filtreSite")}</label>
        <select id={idFiltre} value={siteId} onChange={(evenement) => setSiteId(evenement.currentTarget.value)}>
          <option value="">{t("menu.tousLesSites")}</option>
          {sites.map((site) => <option key={site.id} value={site.id}>{`${site.code} — ${site.nom}`}</option>)}
        </select>
      </div>
      {peutEcrire && (
        <div className="actions">
          <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("menu.nouveau")}</button>
        </div>
      )}
      <ListeCycles key={siteId} siteId={siteId} sites={sites} onOuvrir={setModale} />
      {modale !== null && <ModaleCourante modale={modale} sites={sites} peutEcrire={peutEcrire} onFermer={() => setModale(null)} />}
    </main>
  );
}
