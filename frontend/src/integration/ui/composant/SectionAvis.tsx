import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAvis } from "../../application/cas-utilisation/useEchanges";
import { instantDe } from "../../domaine/regle/echanges";
import { DetailAvis } from "./DetailAvis";

const COLONNES: readonly string[] = ["numero", "commande", "recu", "lignes", "actions"];

/** Avis de livraison reçus des fournisseurs, filtrés par numéro de commande ; « Écarts » montre la comparaison. */
export function SectionAvis() {
  const { t, i18n } = useTranslation();
  const id = useId();
  const [commande, setCommande] = useState("");
  const [page, setPage] = useState(1);
  const [consulte, setConsulte] = useState<string | null>(null);
  const avis = useAvis(commande.trim(), page);
  const libelle = (cle: string) => t(`integration.echanges.avis.colonne.${cle}`);
  return (
    <section aria-labelledby="titre-avis">
      <h2 id="titre-avis">{t("integration.echanges.avis.titre")}</h2>
      <div className="champ">
        <label htmlFor={id}>{t("integration.echanges.avis.filtre")}</label>
        <input id={id} type="search" value={commande} onChange={(evenement) => { setCommande(evenement.target.value); setPage(1); }} />
      </div>
      <div role="status" aria-live="polite">
        {avis.isSuccess && <p>{t("integration.echanges.avis.resultats", { count: avis.data.total })}</p>}
      </div>
      {avis.isError && <AlerteErreur erreur={avis.error} />}
      {avis.isSuccess && avis.data.elements.length > 0 && (
        <>
          <table className="tableau-empile">
            <thead><tr>{COLONNES.map((cle) => <th key={cle} scope="col">{libelle(cle)}</th>)}</tr></thead>
            <tbody>{avis.data.elements.map((element) => (
              <tr key={element.id}>
                <td data-libelle={libelle("numero")}>{element.numero}</td>
                <td data-libelle={libelle("commande")}>{element.numeroCommande}</td>
                <td data-libelle={libelle("recu")}>{instantDe(element.recuLe, i18n.language)}</td>
                <td data-libelle={libelle("lignes")}>{element.lignes}</td>
                <td data-libelle={libelle("actions")}><button type="button" onClick={() => setConsulte(element.id)}
                  aria-label={t("integration.echanges.avis.ecartsDe", { numero: element.numero })}>{t("integration.echanges.avis.voir")}</button></td>
              </tr>))}</tbody>
          </table>
          <Pagination page={avis.data.page} totalPages={avis.data.totalPages} onChanger={setPage} />
        </>
      )}
      {consulte !== null && <DetailAvis key={consulte} id={consulte} onFermer={() => setConsulte(null)} />}
    </section>
  );
}
