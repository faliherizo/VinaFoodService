import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Onglets } from "../composant/Onglets";
import { useReferencesFinance, useTransferts } from "../../application/cas-utilisation/useFinance";
import type { ReferencesFinance, Transfert, TransfertCree } from "../../domaine/modele/Finance";
import { ChoixSiteTransferts } from "../composant/ChoixSiteTransferts";
import { PanneauTransferts } from "../composant/PanneauTransferts";
import type { ActionsTransfert } from "../composant/TableauTransferts";
import { useFormatMontant } from "../composant/useFormats";
import { ModaleAnnulation } from "../modale/ModaleAnnulation";
import { ModaleDecision } from "../modale/ModaleDecision";
import { ModaleNouveauTransfert } from "../modale/ModaleNouveauTransfert";
import { ModaleReception } from "../modale/ModaleReception";
import { ModaleSeuil } from "../modale/ModaleSeuil";

interface Proprietes {
  /** `finance.transferer` : envoyer depuis un site émetteur de la portée, recevoir au site bénéficiaire. */
  readonly peutTransferer: boolean;
  /** `finance.approuver` : onglet « À approuver », approbation ou refus. */
  readonly peutApprouver: boolean;
  /** `finance.parametrer` : seuil d'approbation du tenant. */
  readonly peutParametrer: boolean;
}

type Modale = { readonly nature: "nouveau" } | { readonly nature: "seuil" } | { readonly nature: "reception"; readonly id: string }
  | { readonly nature: "decision"; readonly id: string } | { readonly nature: "annulation"; readonly id: string };

/** Suites d'une modale réussie : le transfert envoyé, ou le numéro du transfert annulé. */
interface Suites {
  readonly onEnvoye: (cree: TransfertCree) => void;
  readonly onAnnule: (numero: string) => void;
  readonly onFermer: () => void;
}

const AUCUNE_REFERENCE: ReferencesFinance = { typesCharge: [], unites: [], sites: [], seuilApprobation: null, cataloguesManquants: [] };

function ModaleOuverte({ modale, siteId, references, suites }: { readonly modale: Modale | null; readonly siteId: string;
  readonly references: ReferencesFinance; readonly suites: Suites }) {
  if (modale === null) return null;
  const { onEnvoye, onAnnule, onFermer } = suites;
  if (modale.nature === "nouveau") return <ModaleNouveauTransfert siteId={siteId} references={references} onEnvoye={onEnvoye} onFermer={onFermer} />;
  if (modale.nature === "seuil") return <ModaleSeuil onFermer={onFermer} />;
  if (modale.nature === "reception") return <ModaleReception transfertId={modale.id} references={references} onFermer={onFermer} />;
  if (modale.nature === "annulation") {
    return <ModaleAnnulation transfertId={modale.id} references={references} onAnnule={onAnnule} onFermer={onFermer} />;
  }
  return <ModaleDecision transfertId={modale.id} references={references} onFermer={onFermer} />;
}

/** Bandeau d'information : seuil du tenant et rôle de la réception. */
function Bandeau({ references }: { readonly references: ReferencesFinance }) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  return (
    <div className="bandeau-info" role="note">
      <p>{references.seuilApprobation === null ? t("finance.bandeau.sansSeuil")
        : t("finance.bandeau.seuil", { montant: montant(references.seuilApprobation) })}</p>
      <p>{t("finance.bandeau.reception")}</p>
    </div>
  );
}

/** Onglets du site : « Envoyés », « Reçus » et, pour qui approuve, « À approuver (n) ». */
function TransfertsDuSite({ siteId, references, peutApprouver, actions }: { readonly siteId: string; readonly references: ReferencesFinance;
  readonly peutApprouver: boolean; readonly actions: ActionsTransfert }) {
  const { t } = useTranslation();
  const aApprouver = useTransferts(siteId, "A_APPROUVER", 1, peutApprouver);
  const onglets = [
    { cle: "envoyes", libelle: t("finance.onglet.ENVOYES"), contenu: <PanneauTransferts siteId={siteId} sens="ENVOYES" references={references} actions={actions} /> },
    { cle: "recus", libelle: t("finance.onglet.RECUS"), contenu: <PanneauTransferts siteId={siteId} sens="RECUS" references={references} actions={actions} /> },
  ];
  const decision = peutApprouver ? [{ cle: "a-approuver", libelle: t("finance.onglet.A_APPROUVER", { count: aApprouver.data?.total ?? 0 }),
    contenu: <PanneauTransferts siteId={siteId} sens="A_APPROUVER" references={references} actions={actions} /> }] : [];
  return <Onglets libelle={t("finance.onglets")} onglets={[...onglets, ...decision]} />;
}

/** Actions de ligne offertes selon les permissions : recevoir et annuler (finance.transferer), décider (finance.approuver). */
function actionsPermises(peutTransferer: boolean, peutApprouver: boolean, ouvrir: (modale: Modale) => void): ActionsTransfert {
  return {
    ...(peutTransferer ? { onRecevoir: (transfert: Transfert) => ouvrir({ nature: "reception", id: transfert.id }),
      onAnnuler: (transfert: Transfert) => ouvrir({ nature: "annulation", id: transfert.id }) } : {}),
    ...(peutApprouver ? { onDecider: (transfert: Transfert) => ouvrir({ nature: "decision", id: transfert.id }) } : {}),
  };
}

/** « Nouveau transfert » (site émetteur) et « Seuil d'approbation » (finance.parametrer), à côté du choix du site. */
function BoutonsBarre({ peutEnvoyer, peutParametrer, onOuvrir }: { readonly peutEnvoyer: boolean; readonly peutParametrer: boolean;
  readonly onOuvrir: (modale: Modale) => void }) {
  const { t } = useTranslation();
  return (
    <>
      {peutEnvoyer && <button type="button" onClick={() => onOuvrir({ nature: "nouveau" })}>{t("finance.nouveau.ouvrir")}</button>}
      {peutParametrer && <button type="button" onClick={() => onOuvrir({ nature: "seuil" })}>{t("finance.seuil.ouvrir")}</button>}
    </>
  );
}

/** Transactions intersites (VF-23, VF-58, EF-54 ; maquette 19) : transferts du site, envoi avec lots, approbation, réception, annulation en transit. */
export function PageTransferts({ peutTransferer, peutApprouver, peutParametrer }: Proprietes) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const siteId = parametres.get("site") ?? "";
  const [modale, setModale] = useState<Modale | null>(null);
  const [annonce, setAnnonce] = useState("");
  const lecture = useReferencesFinance();
  const references = lecture.data ?? AUCUNE_REFERENCE;
  const estEmetteur = references.sites.some((site) => site.id === siteId && site.emetteur && site.actif);
  const actions = actionsPermises(peutTransferer, peutApprouver, setModale);
  const annoncer = (message: string) => {
    setAnnonce(message);
    setModale(null);
  };
  const suites: Suites = { onEnvoye: (cree) => annoncer(t(`finance.envoye.${cree.etat}`, { numero: cree.numero })),
    onAnnule: (numero) => annoncer(t("finance.annulation.annule", { numero })), onFermer: () => setModale(null) };
  return (
    <main>
      <h1>{t("finance.titre")}</h1>
      <p>{t("finance.explication")}</p>
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {lecture.data !== undefined && <Bandeau references={references} />}
      <div className="barre-transferts">
        <ChoixSiteTransferts sites={references.sites} siteId={siteId} onChoisir={(id) => setParametres(id === "" ? {} : { site: id })} />
        <BoutonsBarre peutEnvoyer={peutTransferer && estEmetteur} peutParametrer={peutParametrer} onOuvrir={setModale} />
      </div>
      {annonce !== "" && <p role="status">{annonce}</p>}
      {siteId === "" ? <p>{t("finance.invitationSite")}</p>
        : <TransfertsDuSite key={siteId} siteId={siteId} references={references} peutApprouver={peutApprouver} actions={actions} />}
      <ModaleOuverte modale={modale} siteId={siteId} references={references} suites={suites} />
    </main>
  );
}
