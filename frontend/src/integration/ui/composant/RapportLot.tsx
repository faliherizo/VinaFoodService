import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useLignesLot, useLot, useTelechargerRapport } from "../../application/cas-utilisation/useReprise";
import type { LigneLot, LotReprise, StatutLigne } from "../../domaine/modele/Reprise";
import { numeroLot } from "../../domaine/regle/reprise";

interface Proprietes {
  readonly id: string;
  readonly onFermer: () => void;
}

/** Erreurs d'une ligne, chacune avec sa colonne : le message dit quoi corriger. */
function Erreurs({ ligne }: { readonly ligne: LigneLot }) {
  const { t } = useTranslation();
  if (ligne.erreurs.length === 0) return null;
  return (
    <ul className="erreurs-ligne">
      {ligne.erreurs.map((erreur) => {
        const message = t(`commun.erreur.${erreur.code}`, { defaultValue: erreur.code });
        return (
          <li key={`${erreur.colonne ?? "ligne"}-${erreur.code}`}>
            {erreur.colonne === null ? message : t("integration.reprise.lignes.erreurColonne", { colonne: erreur.colonne, message })}
          </li>
        );
      })}
    </ul>
  );
}

function TableauLignes({ lignes }: { readonly lignes: readonly LigneLot[] }) {
  const { t } = useTranslation();
  const colonnes = { ligne: t("integration.reprise.lignes.colonne.ligne"), cle: t("integration.reprise.lignes.colonne.cle"),
    statut: t("integration.reprise.lignes.colonne.statut") };
  return (
    <table className="tableau-empile">
      <thead>
        <tr>{Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}</tr>
      </thead>
      <tbody>
        {lignes.map((ligne) => (
          <tr key={ligne.numero}>
            <td data-libelle={colonnes.ligne}>{ligne.numero}</td>
            <td data-libelle={colonnes.cle}>{ligne.cle}</td>
            <td data-libelle={colonnes.statut}>{t(`integration.reprise.statut.${ligne.statut}`)}<Erreurs ligne={ligne} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** Lignes paginées du lot, toutes ou les seules rejetées. */
function LignesDuLot({ id, statut }: { readonly id: string; readonly statut: StatutLigne | "" }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const lignes = useLignesLot(id, statut, page);
  return (
    <>
      <p role="status" aria-live="polite">
        {lignes.isSuccess ? t("integration.reprise.lignes.resultats", { count: lignes.data.total }) : ""}
      </p>
      {lignes.isError && <AlerteErreur erreur={lignes.error} />}
      {lignes.isSuccess && lignes.data.elements.length > 0 && (
        <>
          <TableauLignes lignes={lignes.data.elements} />
          <Pagination page={lignes.data.page} totalPages={lignes.data.totalPages} onChanger={setPage} />
        </>
      )}
    </>
  );
}

function Resume({ lot }: { readonly lot: LotReprise }) {
  const { t } = useTranslation();
  return (
    <dl className="fiche-generale">
      <dt>{t("integration.reprise.lots.colonne.type")}</dt>
      <dd>{t(`integration.reprise.types.${lot.type}`, { defaultValue: lot.type })}</dd>
      <dt>{t("integration.reprise.lots.colonne.etat")}</dt>
      <dd>{t(`integration.reprise.etat.${lot.etat}`)}</dd>
      <dt>{t("integration.reprise.lots.colonne.lignes")}</dt>
      <dd>{t("integration.reprise.rapport.compteurs", { ...lot.lignes })}</dd>
      <dt>{t("integration.reprise.rapport.applications")}</dt>
      <dd>{lot.applications}</dd>
    </dl>
  );
}

/** Rapport d'un lot (EF-59) : résumé, lignes avec leurs erreurs par colonne, téléchargement du rapport CSV. */
export function RapportLot({ id, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const idFiltre = useId();
  const [seulementRejetees, setSeulementRejetees] = useState(false);
  const lot = useLot(id);
  const telechargement = useTelechargerRapport();
  const enregistrer = useEnregistrerFichier();
  const statut: StatutLigne | "" = seulementRejetees ? "REJETEE" : "";
  return (
    <section aria-labelledby="titre-rapport-lot" className="rapport-lot">
      {lot.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lot.isError && <AlerteErreur erreur={lot.error} />}
      {lot.isSuccess && (
        <>
          <h2 id="titre-rapport-lot">{t("integration.reprise.rapport.titre", { numero: numeroLot(lot.data.numero) })}</h2>
          <Resume lot={lot.data} />
          {telechargement.isError && <AlerteErreur erreur={telechargement.error} />}
          <div className="actions">
            <button type="button" disabled={telechargement.isPending}
              onClick={() => telechargement.mutate(id, { onSuccess: enregistrer })}>{t("integration.reprise.rapport.telecharger")}</button>
            <button type="button" onClick={onFermer}>{t("integration.reprise.rapport.fermer")}</button>
          </div>
          <label className="case" htmlFor={idFiltre}>
            <input id={idFiltre} type="checkbox" checked={seulementRejetees}
              onChange={(evenement) => setSeulementRejetees(evenement.target.checked)} />
            {t("integration.reprise.rapport.seulementRejetees")}
          </label>
          <LignesDuLot key={statut} id={id} statut={statut} />
        </>
      )}
    </section>
  );
}
