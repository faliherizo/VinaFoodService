import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useChargementsComptables, useRejets } from "../../application/cas-utilisation/useConnecteurFinancier";
import type { ChargementComptable } from "../../domaine/modele/ConnecteurFinancier";
import { instantDe } from "../../domaine/regle/echanges";

const COLONNES: readonly string[] = ["type", "fin", "declenchement", "issue", "lues", "importees", "dejaPresentes", "rejetees", "actions"];
const COLONNES_REJETS: readonly string[] = ["rang", "reference", "motif"];

interface ProprietesRangee {
  readonly chargement: ChargementComptable;
  readonly onQuarantaine: (chargement: ChargementComptable) => void;
}

function Rangee({ chargement, onQuarantaine }: ProprietesRangee) {
  const { t, i18n } = useTranslation();
  const libelle = (cle: string) => t(`integration.financier.chargements.colonne.${cle}`);
  const type = t(`integration.financier.chargement.type.${chargement.type}`);
  return (
    <tr>
      <td data-libelle={libelle("type")}>{type}</td>
      <td data-libelle={libelle("fin")}>{instantDe(chargement.fin, i18n.language)}</td>
      <td data-libelle={libelle("declenchement")}>{t(`integration.financier.chargements.declenchement.${chargement.declenchement}`,
        { defaultValue: chargement.declenchement })}</td>
      <td data-libelle={libelle("issue")}>{chargement.echec === null ? t("integration.echanges.issue.SUCCES")
        : `${t("integration.echanges.issue.ECHEC")} — ${t(`commun.erreur.${chargement.echec}`, { defaultValue: chargement.echec })}`}</td>
      <td data-libelle={libelle("lues")}>{chargement.lues}</td>
      <td data-libelle={libelle("importees")}>{chargement.importees}</td>
      <td data-libelle={libelle("dejaPresentes")}>{chargement.dejaPresentes}</td>
      <td data-libelle={libelle("rejetees")}>{chargement.rejetees}</td>
      <td data-libelle={libelle("actions")}>
        {chargement.rejetees > 0 && (
          <button type="button" onClick={() => onQuarantaine(chargement)}
            aria-label={t("integration.financier.quarantaine.voirDe", { type, fin: instantDe(chargement.fin, i18n.language) })}>
            {t("integration.financier.quarantaine.voir")}
          </button>
        )}
      </td>
    </tr>
  );
}

/** Lignes rejetées d'un chargement : rang, référence du document et motif traduit, qui dit quoi corriger. */
function Quarantaine({ chargement, onFermer }: { readonly chargement: ChargementComptable; readonly onFermer: () => void }) {
  const { t, i18n } = useTranslation();
  const [page, setPage] = useState(1);
  const rejets = useRejets(chargement.id, page);
  return (
    <section aria-labelledby="titre-quarantaine">
      <h3 id="titre-quarantaine">{t("integration.financier.quarantaine.titre", {
        type: t(`integration.financier.chargement.type.${chargement.type}`), fin: instantDe(chargement.fin, i18n.language) })}</h3>
      {rejets.isError && <AlerteErreur erreur={rejets.error} />}
      {rejets.isSuccess && (
        <>
          <table className="tableau-empile">
            <thead><tr>{COLONNES_REJETS.map((cle) => (
              <th key={cle} scope="col">{t(`integration.financier.quarantaine.colonne.${cle}`)}</th>))}</tr></thead>
            <tbody>{rejets.data.elements.map((rejet) => (
              <tr key={rejet.rang}>
                <td data-libelle={t("integration.financier.quarantaine.colonne.rang")}>{rejet.rang}</td>
                <td data-libelle={t("integration.financier.quarantaine.colonne.reference")}>{rejet.reference ?? "—"}</td>
                <td data-libelle={t("integration.financier.quarantaine.colonne.motif")}>
                  {t(`commun.erreur.${rejet.motif}`, { defaultValue: rejet.motif })}</td>
              </tr>))}</tbody>
          </table>
          <Pagination page={rejets.data.page} totalPages={rejets.data.totalPages} onChanger={setPage} />
        </>
      )}
      <div className="actions"><button type="button" onClick={onFermer}>{t("integration.financier.quarantaine.fermer")}</button></div>
    </section>
  );
}

/** Chargements comptables, du plus récent au plus ancien, avec leurs compteurs ; la quarantaine d'un chargement s'ouvre dessous. */
export function SectionChargementsComptables() {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [ouvert, setOuvert] = useState<ChargementComptable | null>(null);
  const chargements = useChargementsComptables(page);
  return (
    <section aria-labelledby="titre-chargements-comptables">
      <h2 id="titre-chargements-comptables">{t("integration.financier.chargements.titre")}</h2>
      <div role="status" aria-live="polite">
        {chargements.isSuccess && <p>{t("integration.financier.chargements.resultats", { count: chargements.data.total })}</p>}
      </div>
      {chargements.isError && <AlerteErreur erreur={chargements.error} />}
      {chargements.isSuccess && chargements.data.elements.length > 0 && (
        <>
          <table className="tableau-empile">
            <thead><tr>{COLONNES.map((cle) => (
              <th key={cle} scope="col">{t(`integration.financier.chargements.colonne.${cle}`)}</th>))}</tr></thead>
            <tbody>{chargements.data.elements.map((chargement) => (
              <Rangee key={chargement.id} chargement={chargement} onQuarantaine={setOuvert} />))}</tbody>
          </table>
          <Pagination page={chargements.data.page} totalPages={chargements.data.totalPages} onChanger={setPage} />
        </>
      )}
      {ouvert !== null && <Quarantaine key={ouvert.id} chargement={ouvert} onFermer={() => setOuvert(null)} />}
    </section>
  );
}
