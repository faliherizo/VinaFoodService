import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useHotes, useConnecteurs, useTesterConnecteur, useTirerPrix } from "../../application/cas-utilisation/useEchanges";
import { ModaleHotes } from "../modale/ModaleHotes";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import type { ConnecteurFournisseur, ResultatTirage } from "../../domaine/modele/Echanges";
import { ModaleConnecteur } from "../modale/ModaleConnecteur";
import { TableauConnecteurs } from "../composant/TableauConnecteurs";
import { JournalEchanges, type FiltreJournal } from "../composant/JournalEchanges";
import { SectionAvis } from "../composant/SectionAvis";
import { SectionEnvois } from "../composant/SectionEnvois";

interface Proprietes {
  /** `integration.connecter` : modification proposée. */
  readonly peutConnecter: boolean;
}

/** Hôtes autorisés du tenant : seuls ceux-ci peuvent être appelés par un connecteur (SSRF, ADR 0157). */
function SectionHotes({ peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  const hotes = useHotes();
  const [ouverte, setOuverte] = useState(false);
  return (
    <section aria-labelledby="titre-hotes">
      <h2 id="titre-hotes">{t("integration.echanges.hotes.titre")}</h2>
      <p>{t("integration.echanges.hotes.explication")}</p>
      {hotes.isError && <AlerteErreur erreur={hotes.error} />}
      {hotes.isSuccess && (hotes.data.hotes.length === 0
        ? <p>{t("integration.echanges.hotes.aucun")}</p>
        : <ul>{hotes.data.hotes.map((hote) => <li key={hote}><code>{hote}</code></li>)}</ul>)}
      {peutConnecter && hotes.isSuccess && (
        <div className="actions">
          <button type="button" onClick={() => setOuverte(true)}>{t("integration.echanges.hotes.modifier")}</button>
        </div>
      )}
      {ouverte && hotes.isSuccess && <ModaleHotes hotes={hotes.data} onFermer={() => setOuverte(false)} />}
    </section>
  );
}

interface ProprietesConnecteurs extends Proprietes {
  readonly onJournal: (connecteur: ConnecteurFournisseur) => void;
}

interface Annonce {
  readonly nom: string;
  readonly resultat: ResultatTirage;
}

function TexteAnnonce({ annonce }: { readonly annonce: Annonce }) {
  const { t } = useTranslation();
  const { nom, resultat } = annonce;
  const detail = resultat.code === null ? "" : ` ${t(`commun.erreur.${resultat.code}`, { defaultValue: resultat.code })}`;
  return <p>{t(`integration.echanges.resultat.${resultat.type}.${resultat.resultat}`, { nom, lignes: resultat.lignes ?? 0,
    quarantaine: resultat.enQuarantaine ?? 0 }) + detail}</p>;
}

/** Connecteurs paginés ; « Tirer les prix » et « Tester » annoncent leur résultat (`aria-live`), le réglage passe par une modale. */
function SectionConnecteurs({ peutConnecter, onJournal }: ProprietesConnecteurs) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [regle, setRegle] = useState<ConnecteurFournisseur | "nouveau" | null>(null);
  const [annonce, setAnnonce] = useState<Annonce | null>(null);
  const connecteurs = useConnecteurs(page);
  const tirer = useTirerPrix();
  const tester = useTesterConnecteur();
  const annoncer = (connecteur: ConnecteurFournisseur) => ({ onSuccess: (resultat: ResultatTirage) =>
    setAnnonce({ nom: connecteur.fournisseurNom, resultat }) });
  const ecriture = peutConnecter ? { onRegler: setRegle, onTirer: (connecteur: ConnecteurFournisseur) =>
    tirer.mutate(connecteur.fournisseur, annoncer(connecteur)), onTester: (connecteur: ConnecteurFournisseur) =>
    tester.mutate(connecteur.fournisseur, annoncer(connecteur)) } : {};
  return (
    <section aria-labelledby="titre-connecteurs">
      <h2 id="titre-connecteurs">{t("integration.echanges.connecteurs.titre")}</h2>
      <div role="status" aria-live="polite">
        {annonce !== null && <TexteAnnonce annonce={annonce} />}
        {connecteurs.isSuccess && <p>{t("integration.echanges.connecteurs.resultats", { count: connecteurs.data.total })}</p>}
      </div>
      {[connecteurs.error, tirer.error, tester.error].filter((erreur) => erreur !== null)
        .map((erreur, rang) => <AlerteErreur key={rang} erreur={erreur} />)}
      {peutConnecter && <div className="actions"><button type="button" onClick={() => setRegle("nouveau")}>
        {t("integration.echanges.connecteurs.relier")}</button></div>}
      {connecteurs.isSuccess && connecteurs.data.elements.length > 0 && (
        <>
          <TableauConnecteurs connecteurs={connecteurs.data.elements} maintenant={new Date()} onJournal={onJournal} {...ecriture} />
          <Pagination page={connecteurs.data.page} totalPages={connecteurs.data.totalPages} onChanger={setPage} />
        </>
      )}
      {regle !== null && <ModaleConnecteur connecteur={regle === "nouveau" ? undefined : regle} onFermer={() => setRegle(null)} />}
    </section>
  );
}

/**
 * Connecteurs fournisseurs (VF-28 ; EF-09, EF-37, EF-41) : hôtes autorisés, tableau de bord des connecteurs, journal, envois de
 * bons et avis de livraison. Sans `integration.connecter`, tout se consulte et rien ne s'écrit.
 */
export function PageConnecteursFournisseurs({ peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  const [filtre, setFiltre] = useState<FiltreJournal | null>(null);
  const journal = (connecteur: ConnecteurFournisseur) => setFiltre({ id: connecteur.fournisseur, nom: connecteur.fournisseurNom });
  return (
    <>
      <p>{t("integration.echanges.explication")}</p>
      <SectionHotes peutConnecter={peutConnecter} />
      <SectionConnecteurs peutConnecter={peutConnecter} onJournal={journal} />
      <JournalEchanges key={filtre?.id ?? "tous"} filtre={filtre} onToutVoir={() => setFiltre(null)} />
      <SectionEnvois peutConnecter={peutConnecter} />
      <SectionAvis />
    </>
  );
}
