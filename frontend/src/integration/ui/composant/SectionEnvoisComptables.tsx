import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useEnvoisComptables, useRelancerEnvoiComptable } from "../../application/cas-utilisation/useConnecteurFinancier";
import type { EnvoiComptable, EtatEnvoiComptable } from "../../domaine/modele/ConnecteurFinancier";
import { ETATS_ENVOI } from "../../domaine/modele/Echanges";
import { estRelancable, instantDe } from "../../domaine/regle/echanges";

const COLONNES: readonly string[] = ["type", "reference", "etat", "essais", "quand", "actions"];

interface ProprietesRangee {
  readonly envoi: EnvoiComptable;
  readonly onRelancer?: ((envoi: EnvoiComptable) => void) | undefined;
}

function Rangee({ envoi, onRelancer }: ProprietesRangee) {
  const { t, i18n } = useTranslation();
  const libelle = (cle: string) => t(`integration.financier.envois.colonne.${cle}`);
  return (
    <tr>
      <td data-libelle={libelle("type")}>{t(`integration.financier.envois.type.${envoi.type}`, { defaultValue: envoi.type })}</td>
      <td data-libelle={libelle("reference")}>{envoi.reference}</td>
      <td data-libelle={libelle("etat")}>{t(`integration.echanges.envois.etat.${envoi.etat}`)}
        {envoi.dernierCode !== null && <> — {t(`commun.erreur.${envoi.dernierCode}`, { defaultValue: envoi.dernierCode })}</>}</td>
      <td data-libelle={libelle("essais")}>{envoi.essais}</td>
      <td data-libelle={libelle("quand")}>{instantDe(envoi.etat === "ENVOYE" ? envoi.envoyeLe : envoi.prochainEssai, i18n.language)}</td>
      <td data-libelle={libelle("actions")}>
        {onRelancer !== undefined && estRelancable(envoi.etat) && (
          <button type="button" onClick={() => onRelancer(envoi)}
            aria-label={t("integration.financier.envois.relancerLe", { reference: envoi.reference })}>
            {t("integration.echanges.envois.relancer")}
          </button>
        )}
      </td>
    </tr>
  );
}

/** Boîte d'envoi comptable (engagements, demandes de crédit ou de charge) : état filtrable, relance d'un envoi abandonné annoncée. */
export function SectionEnvoisComptables({ peutConnecter }: { readonly peutConnecter: boolean }) {
  const { t } = useTranslation();
  const id = useId();
  const [etat, setEtat] = useState<EtatEnvoiComptable | "">("");
  const [page, setPage] = useState(1);
  const [relance, setRelance] = useState<string | null>(null);
  const envois = useEnvoisComptables(etat, page);
  const relancer = useRelancerEnvoiComptable();
  const surRelance = (envoi: EnvoiComptable) => relancer.mutate(envoi.id, { onSuccess: () => setRelance(envoi.reference) });
  return (
    <section aria-labelledby="titre-envois-comptables">
      <h2 id="titre-envois-comptables">{t("integration.financier.envois.titre")}</h2>
      <div className="champ">
        <label htmlFor={id}>{t("integration.echanges.envois.filtre")}</label>
        <select id={id} value={etat} onChange={(evenement) => { setEtat(evenement.target.value as EtatEnvoiComptable | ""); setPage(1); }}>
          <option value="">{t("integration.echanges.envois.tous")}</option>
          {ETATS_ENVOI.map((valeur) => <option key={valeur} value={valeur}>{t(`integration.echanges.envois.etat.${valeur}`)}</option>)}
        </select>
      </div>
      <div role="status" aria-live="polite">
        {relance !== null && <p>{t("integration.financier.envois.relance", { reference: relance })}</p>}
        {envois.isSuccess && <p>{t("integration.echanges.envois.resultats", { count: envois.data.total })}</p>}
      </div>
      {[envois.error, relancer.error].filter((erreur) => erreur !== null).map((erreur, rang) => <AlerteErreur key={rang} erreur={erreur} />)}
      {envois.isSuccess && envois.data.elements.length > 0 && (
        <>
          <table className="tableau-empile">
            <thead><tr>{COLONNES.map((cle) => (
              <th key={cle} scope="col">{t(`integration.financier.envois.colonne.${cle}`)}</th>))}</tr></thead>
            <tbody>{envois.data.elements.map((envoi) => (
              <Rangee key={envoi.id} envoi={envoi} onRelancer={peutConnecter ? surRelance : undefined} />))}</tbody>
          </table>
          <Pagination page={envois.data.page} totalPages={envois.data.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
