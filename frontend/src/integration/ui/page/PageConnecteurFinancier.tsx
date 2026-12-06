import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import {
  useChargerDonneesComptables, useConnecteurFinancier, useCorrespondances, useRetirerCorrespondance, useTesterConnecteurFinancier,
} from "../../application/cas-utilisation/useConnecteurFinancier";
import { TYPES_CORRESPONDANCE, type Correspondance, type TypeCorrespondance } from "../../domaine/modele/ConnecteurFinancier";
import { chargementsOfferts } from "../../domaine/regle/connecteurFinancier";
import { ResumeConnecteurFinancier, TexteAnnonce, type Annonce } from "../composant/ResumeConnecteurFinancier";
import { SectionChargementsComptables } from "../composant/SectionChargementsComptables";
import { SectionEnvoisComptables } from "../composant/SectionEnvoisComptables";
import { TableauCorrespondances } from "../composant/TableauCorrespondances";
import { ModaleConnecteurFinancier } from "../modale/ModaleConnecteurFinancier";
import { ModaleCorrespondance } from "../modale/ModaleCorrespondance";

interface Proprietes {
  /** `integration.connecter` : réglage, essai, chargement, correspondances et relance proposés. */
  readonly peutConnecter: boolean;
}

/**
 * Connecteur financier (VF-27 ; EF-56) : état, stratégie, fraîcheur des données comptables et prochains chargements ; « Régler »
 * ouvre une modale, « Tester » et « Charger … » annoncent leur issue (`aria-live`).
 */
function SectionConnecteurFinancier({ peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  const connecteur = useConnecteurFinancier();
  const tester = useTesterConnecteurFinancier();
  const charger = useChargerDonneesComptables();
  const [regle, setRegle] = useState(false);
  const [annonce, setAnnonce] = useState<Annonce | null>(null);
  const lu = connecteur.isSuccess ? connecteur.data : null;
  return (
    <section aria-labelledby="titre-financier">
      <h2 id="titre-financier">{t("integration.financier.titre")}</h2>
      <div role="status" aria-live="polite">{annonce !== null && <TexteAnnonce annonce={annonce} />}</div>
      {[connecteur.error, tester.error, charger.error].filter((erreur) => erreur !== null)
        .map((erreur, rang) => <AlerteErreur key={rang} erreur={erreur} />)}
      {connecteur.isSuccess && (lu === null ? <p>{t("integration.financier.aucun")}</p> : <ResumeConnecteurFinancier connecteur={lu} />)}
      {peutConnecter && connecteur.isSuccess && (
        <div className="actions">
          <button type="button" onClick={() => setRegle(true)}>{t("integration.financier.regler")}</button>
          {lu !== null && <button type="button" disabled={tester.isPending}
            onClick={() => tester.mutate(undefined, { onSuccess: (essai) => setAnnonce({ essai }) })}>{t("integration.financier.tester")}</button>}
          {lu !== null && chargementsOfferts(lu.reglage).map((type) => (
            <button key={type} type="button" disabled={charger.isPending}
              onClick={() => charger.mutate(type, { onSuccess: (chargement) => setAnnonce({ chargement }) })}>
              {t(`integration.financier.chargement.charger.${type}`)}
            </button>
          ))}
        </div>
      )}
      {regle && <ModaleConnecteurFinancier connecteur={lu} onFermer={() => setRegle(false)} />}
    </section>
  );
}

/** Correspondances des codes comptables (centres de coûts, fournisseurs, articles) ; filtrables, paginées, retrait annoncé. */
function SectionCorrespondances({ peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [type, setType] = useState<TypeCorrespondance | "">("");
  const [page, setPage] = useState(1);
  const [ajout, setAjout] = useState(false);
  const [retiree, setRetiree] = useState<string | null>(null);
  const correspondances = useCorrespondances(type, page);
  const retirer = useRetirerCorrespondance();
  const surRetrait = (correspondance: Correspondance) => retirer.mutate(correspondance, { onSuccess: () => setRetiree(correspondance.code) });
  return (
    <section aria-labelledby="titre-correspondances">
      <h2 id="titre-correspondances">{t("integration.financier.correspondances.titre")}</h2>
      <p>{t("integration.financier.correspondances.explication")}</p>
      <div className="champ">
        <label htmlFor={id}>{t("integration.financier.correspondances.filtre")}</label>
        <select id={id} value={type} onChange={(evenement) => { setType(evenement.target.value as TypeCorrespondance | ""); setPage(1); }}>
          <option value="">{t("integration.financier.correspondances.tous")}</option>
          {TYPES_CORRESPONDANCE.map((valeur) => <option key={valeur} value={valeur}>{t(`integration.financier.correspondances.types.${valeur}`)}</option>)}
        </select>
      </div>
      <div role="status" aria-live="polite">
        {retiree !== null && <p>{t("integration.financier.correspondances.retiree", { code: retiree })}</p>}
        {correspondances.isSuccess && <p>{t("integration.financier.correspondances.resultats", { count: correspondances.data.total })}</p>}
      </div>
      {[correspondances.error, retirer.error].filter((erreur) => erreur !== null).map((erreur, rang) => <AlerteErreur key={rang} erreur={erreur} />)}
      {peutConnecter && <div className="actions"><button type="button" onClick={() => setAjout(true)}>
        {t("integration.financier.correspondances.ajouter")}</button></div>}
      {correspondances.isSuccess && correspondances.data.elements.length > 0 && (
        <>
          <TableauCorrespondances correspondances={correspondances.data.elements} onRetirer={peutConnecter ? surRetrait : undefined} />
          <Pagination page={correspondances.data.page} totalPages={correspondances.data.totalPages} onChanger={setPage} />
        </>
      )}
      {ajout && <ModaleCorrespondance onFermer={() => setAjout(false)} />}
    </section>
  );
}

/**
 * Onglet « Connecteur financier » (VF-27 ; EF-56, ENF-04) : connecteur, correspondances, boîte d'envoi comptable et chargements
 * avec leur quarantaine. Sans `integration.connecter`, tout se consulte et rien ne s'écrit.
 */
export function PageConnecteurFinancier({ peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  return (
    <>
      <p>{t("integration.financier.explication")}</p>
      <SectionConnecteurFinancier peutConnecter={peutConnecter} />
      <SectionCorrespondances peutConnecter={peutConnecter} />
      <SectionEnvoisComptables peutConnecter={peutConnecter} />
      <SectionChargementsComptables />
    </>
  );
}
