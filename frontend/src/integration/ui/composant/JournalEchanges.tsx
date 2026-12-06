import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useJournal } from "../../application/cas-utilisation/useEchanges";
import type { Echange } from "../../domaine/modele/Echanges";
import { instantDe } from "../../domaine/regle/echanges";

/** Fournisseur dont le journal est lu ; `null` : tous. */
export interface FiltreJournal {
  readonly id: string;
  readonly nom: string;
}

interface Proprietes {
  readonly filtre: FiltreJournal | null;
  readonly onToutVoir: () => void;
}

function Rangee({ echange }: { readonly echange: Echange }) {
  const { t, i18n } = useTranslation();
  const libelle = (cle: string) => t(`integration.echanges.journal.colonne.${cle}`);
  return (
    <tr>
      <td data-libelle={libelle("le")}>{instantDe(echange.le, i18n.language)}</td>
      <td data-libelle={libelle("type")}>{t(`integration.echanges.type.${echange.type}`)}</td>
      <td data-libelle={libelle("resultat")}>{t(`integration.echanges.issue.${echange.resultat}`)}
        {echange.code !== null && <> — {t(`commun.erreur.${echange.code}`, { defaultValue: echange.code })}</>}</td>
      <td data-libelle={libelle("duree")}>{t("integration.echanges.journal.millisecondes", { count: echange.dureeMillisecondes })}</td>
      <td data-libelle={libelle("volume")}>{echange.volume}</td>
      <td data-libelle={libelle("reference")}>{echange.reference ?? "—"}</td>
    </tr>
  );
}

/** Journal des échanges résumés (type, issue, durée, volume, référence), sans contenu ni secret ; filtré par fournisseur. */
export function JournalEchanges({ filtre, onToutVoir }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const journal = useJournal(filtre?.id ?? "", page);
  const colonnes = ["le", "type", "resultat", "duree", "volume", "reference"];
  return (
    <section aria-labelledby="titre-journal">
      <h2 id="titre-journal">{filtre === null ? t("integration.echanges.journal.titre")
        : t("integration.echanges.journal.titreDe", { nom: filtre.nom })}</h2>
      {filtre !== null && <div className="actions"><button type="button" onClick={onToutVoir}>
        {t("integration.echanges.journal.toutVoir")}</button></div>}
      <div role="status" aria-live="polite">
        {journal.isSuccess && <p>{t("integration.echanges.journal.resultats", { count: journal.data.total })}</p>}
      </div>
      {journal.isError && <AlerteErreur erreur={journal.error} />}
      {journal.isSuccess && journal.data.elements.length > 0 && (
        <>
          <table className="tableau-empile">
            <thead><tr>{colonnes.map((cle) => <th key={cle} scope="col">{t(`integration.echanges.journal.colonne.${cle}`)}</th>)}</tr></thead>
            <tbody>{journal.data.elements.map((echange) => <Rangee key={echange.id} echange={echange} />)}</tbody>
          </table>
          <Pagination page={journal.data.page} totalPages={journal.data.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
