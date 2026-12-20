import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import {
  useChargerDonneesComptables, useConnecteurFinancier, useCorrespondances, useProfilOData, useRetirerCorrespondance,
  useTesterConnecteurFinancier,
} from "../../application/cas-utilisation/useConnecteurFinancier";
import {
  PROTOCOLE_ODATA, TYPES_CORRESPONDANCE, type ConnecteurFinancier, type Correspondance, type TypeCorrespondance,
} from "../../domaine/modele/ConnecteurFinancier";
import { chargementsOfferts } from "../../domaine/regle/connecteurFinancier";
import { ResumeConnecteurFinancier, TexteAnnonce, type Annonce } from "../composant/ResumeConnecteurFinancier";
import { ResumeProfilOData } from "../composant/ResumeProfilOData";
import { SectionChargementsComptables } from "../composant/SectionChargementsComptables";
import { SectionEnvoisComptables } from "../composant/SectionEnvoisComptables";
import { TableauCorrespondances } from "../composant/TableauCorrespondances";
import { ModaleConnecteurFinancier } from "../modale/ModaleConnecteurFinancier";
import { ModaleCorrespondance } from "../modale/ModaleCorrespondance";
import { ModaleProfilOData } from "../modale/ModaleProfilOData";

interface Proprietes {
  /** `integration.connecter` : réglage, essai, chargement, correspondances et relance proposés. */
  readonly peutConnecter: boolean;
}

/** Rechargement complet (VF-41) : sans repère de date, pour reprendre les lignes mises en quarantaine une fois corrigées. */
function CaseComplet({ complet, onChanger }: { readonly complet: boolean; readonly onChanger: (complet: boolean) => void }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label className="case"><input type="checkbox" checked={complet} aria-describedby={id}
        onChange={(evenement) => onChanger(evenement.currentTarget.checked)} />{t("integration.financier.chargement.complet")}</label>
      <p id={id} className="aide">{t("integration.financier.chargement.aideComplet")}</p>
    </div>
  );
}

/** Commandes du connecteur réglé ou non : régler, tester, charger (au besoin tout l'échange) ; chaque issue est annoncée. */
function ActionsConnecteur({ lu, onAnnoncer, onRegler }: { readonly lu: ConnecteurFinancier | null;
  readonly onAnnoncer: (annonce: Annonce) => void; readonly onRegler: () => void }) {
  const { t } = useTranslation();
  const tester = useTesterConnecteurFinancier();
  const charger = useChargerDonneesComptables();
  const [complet, setComplet] = useState(false);
  const offerts = lu === null ? [] : chargementsOfferts(lu.reglage);
  return (
    <>
      {[tester.error, charger.error].filter((erreur) => erreur !== null).map((erreur, rang) => <AlerteErreur key={rang} erreur={erreur} />)}
      <div className="actions">
        <button type="button" onClick={onRegler}>{t("integration.financier.regler")}</button>
        {lu !== null && <button type="button" disabled={tester.isPending}
          onClick={() => tester.mutate(undefined, { onSuccess: (essai) => onAnnoncer({ essai }) })}>{t("integration.financier.tester")}</button>}
        {offerts.map((type) => (
          <button key={type} type="button" disabled={charger.isPending}
            onClick={() => charger.mutate({ type, complet }, { onSuccess: (chargement) => onAnnoncer({ chargement }) })}>
            {t(`integration.financier.chargement.charger.${type}`)}
          </button>
        ))}
      </div>
      {offerts.length > 0 && <CaseComplet complet={complet} onChanger={setComplet} />}
    </>
  );
}

/**
 * Connecteur financier (VF-27 ; EF-56) : état, stratégie, fraîcheur des données comptables et prochains chargements ; « Régler »
 * ouvre une modale, « Tester » et « Charger … » annoncent leur issue (`aria-live`).
 */
function SectionConnecteurFinancier({ peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  const connecteur = useConnecteurFinancier();
  const [regle, setRegle] = useState(false);
  const [annonce, setAnnonce] = useState<Annonce | null>(null);
  const lu = connecteur.isSuccess ? connecteur.data : null;
  return (
    <section aria-labelledby="titre-financier">
      <h2 id="titre-financier">{t("integration.financier.titre")}</h2>
      <div role="status" aria-live="polite">{annonce !== null && <TexteAnnonce annonce={annonce} />}</div>
      {connecteur.isError && <AlerteErreur erreur={connecteur.error} />}
      {connecteur.isSuccess && (lu === null ? <p>{t("integration.financier.aucun")}</p> : <ResumeConnecteurFinancier connecteur={lu} />)}
      {peutConnecter && connecteur.isSuccess && <ActionsConnecteur lu={lu} onAnnoncer={setAnnonce} onRegler={() => setRegle(true)} />}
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
 * Profil OData du connecteur comptable (VF-47 ; EF-56, ENF-04 ; ADR 0175) : noms distants des collections et des champs, champ du
 * filtre incrémental et envoi du secret. Proposé seulement pour la stratégie OData et à qui peut régler le connecteur.
 */
function SectionProfilOData({ peutConnecter }: { readonly peutConnecter: boolean }) {
  const { t } = useTranslation();
  const connecteur = useConnecteurFinancier();
  const estOData = connecteur.data?.reglage.protocole === PROTOCOLE_ODATA;
  if (!peutConnecter || !estOData) return null;
  return <ContenuProfilOData titre={t("integration.financier.profil.titre")} />;
}

function ContenuProfilOData({ titre }: { readonly titre: string }) {
  const { t } = useTranslation();
  const profil = useProfilOData();
  const [modifie, setModifie] = useState(false);
  return (
    <section aria-labelledby="titre-profil-odata">
      <h2 id="titre-profil-odata">{titre}</h2>
      <p>{t("integration.financier.profil.explication")}</p>
      {profil.isError && <AlerteErreur erreur={profil.error} />}
      {profil.isSuccess && (
        <>
          <div className="actions">
            <button type="button" onClick={() => setModifie(true)}>{t("integration.financier.profil.modifier")}</button>
          </div>
          <ResumeProfilOData profil={profil.data} />
          {modifie && <ModaleProfilOData profil={profil.data} onFermer={() => setModifie(false)} />}
        </>
      )}
    </section>
  );
}

/**
 * Onglet « Connecteur financier » (VF-27 ; EF-56, ENF-04) : connecteur, profil OData (VF-47), correspondances, boîte d'envoi
 * comptable et chargements avec leur quarantaine. Sans `integration.connecter`, tout se consulte et rien ne s'écrit.
 */
export function PageConnecteurFinancier({ peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  return (
    <>
      <p>{t("integration.financier.explication")}</p>
      <SectionConnecteurFinancier peutConnecter={peutConnecter} />
      <SectionProfilOData peutConnecter={peutConnecter} />
      <SectionCorrespondances peutConnecter={peutConnecter} />
      <SectionEnvoisComptables peutConnecter={peutConnecter} />
      <SectionChargementsComptables />
    </>
  );
}
