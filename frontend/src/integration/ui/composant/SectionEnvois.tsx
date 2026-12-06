import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useEnvois, useRelancerEnvoi } from "../../application/cas-utilisation/useEchanges";
import { ETATS_ENVOI, type EnvoiBon, type EtatEnvoi } from "../../domaine/modele/Echanges";
import { estRelancable, instantDe } from "../../domaine/regle/echanges";

const COLONNES: readonly string[] = ["commande", "etat", "essais", "quand", "actions"];

interface ProprietesRangee {
  readonly envoi: EnvoiBon;
  readonly onRelancer?: ((envoi: EnvoiBon) => void) | undefined;
}

function Rangee({ envoi, onRelancer }: ProprietesRangee) {
  const { t, i18n } = useTranslation();
  const libelle = (cle: string) => t(`integration.echanges.envois.colonne.${cle}`);
  return (
    <tr>
      <td data-libelle={libelle("commande")}>{envoi.numeroCommande}</td>
      <td data-libelle={libelle("etat")}>{t(`integration.echanges.envois.etat.${envoi.etat}`)}
        {envoi.dernierCode !== null && <> — {t(`commun.erreur.${envoi.dernierCode}`, { defaultValue: envoi.dernierCode })}</>}</td>
      <td data-libelle={libelle("essais")}>{envoi.essais}</td>
      <td data-libelle={libelle("quand")}>{instantDe(envoi.etat === "ENVOYE" ? envoi.envoyeLe : envoi.prochainEssai, i18n.language)}</td>
      <td data-libelle={libelle("actions")}>
        {onRelancer !== undefined && estRelancable(envoi.etat) && (
          <button type="button" onClick={() => onRelancer(envoi)}
            aria-label={t("integration.echanges.envois.relancerLe", { numero: envoi.numeroCommande })}>
            {t("integration.echanges.envois.relancer")}
          </button>
        )}
      </td>
    </tr>
  );
}

/** Envois des bons par API : état filtrable, essais bornés, relance d'un envoi abandonné annoncée. */
export function SectionEnvois({ peutConnecter }: { readonly peutConnecter: boolean }) {
  const { t } = useTranslation();
  const id = useId();
  const [etat, setEtat] = useState<EtatEnvoi | "">("");
  const [page, setPage] = useState(1);
  const [relance, setRelance] = useState<string | null>(null);
  const envois = useEnvois(etat, page);
  const relancer = useRelancerEnvoi();
  const surRelance = (envoi: EnvoiBon) => relancer.mutate(envoi.id, { onSuccess: () => setRelance(envoi.numeroCommande) });
  return (
    <section aria-labelledby="titre-envois">
      <h2 id="titre-envois">{t("integration.echanges.envois.titre")}</h2>
      <div className="champ">
        <label htmlFor={id}>{t("integration.echanges.envois.filtre")}</label>
        <select id={id} value={etat} onChange={(evenement) => { setEtat(evenement.target.value as EtatEnvoi | ""); setPage(1); }}>
          <option value="">{t("integration.echanges.envois.tous")}</option>
          {ETATS_ENVOI.map((valeur) => <option key={valeur} value={valeur}>{t(`integration.echanges.envois.etat.${valeur}`)}</option>)}
        </select>
      </div>
      <div role="status" aria-live="polite">
        {relance !== null && <p>{t("integration.echanges.envois.relance", { numero: relance })}</p>}
        {envois.isSuccess && <p>{t("integration.echanges.envois.resultats", { count: envois.data.total })}</p>}
      </div>
      {envois.isError && <AlerteErreur erreur={envois.error} />}
      {relancer.isError && <AlerteErreur erreur={relancer.error} />}
      {envois.isSuccess && envois.data.elements.length > 0 && (
        <>
          <table className="tableau-empile">
            <thead><tr>{COLONNES.map((cle) => (
              <th key={cle} scope="col">{t(`integration.echanges.envois.colonne.${cle}`)}</th>))}</tr></thead>
            <tbody>{envois.data.elements.map((envoi) => (
              <Rangee key={envoi.id} envoi={envoi} onRelancer={peutConnecter ? surRelance : undefined} />))}</tbody>
          </table>
          <Pagination page={envois.data.page} totalPages={envois.data.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}
