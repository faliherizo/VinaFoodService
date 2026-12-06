import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { useSaisirConstat } from "../../application/cas-utilisation/useSynchronisation";
import type { PaquetSite, ReceptionPaquet } from "../../domaine/modele/Synchronisation";
import { choisi, premierArticle } from "../../domaine/regle/synchronisation";

interface Saisie {
  readonly commandeId: string;
  readonly denreeId: string;
  readonly livree: string;
  readonly estConforme: boolean;
  readonly motifId: string;
  readonly retournee: string;
}

function erreurDe(saisie: Saisie): string | null {
  if (saisie.livree.trim() === "" || Number(saisie.livree) < 0) return "synchronisation.saisie.quantiteRequise";
  return !saisie.estConforme && saisie.motifId === "" ? "synchronisation.saisie.motifRequis" : null;
}

function ChampsArticle({ reception, saisie, changer }: { readonly reception: ReceptionPaquet; readonly saisie: Saisie;
  readonly changer: (modification: Partial<Saisie>) => void }) {
  const { t } = useTranslation();
  return (
    <>
      <label htmlFor="constat-article">{t("synchronisation.saisie.article")}</label>
      <select id="constat-article" value={saisie.denreeId} onChange={(evenement) => { changer({ denreeId: evenement.target.value }); }}>
        {reception.articles.map((article) => <option key={article.denreeId} value={article.denreeId}>
          {t("synchronisation.saisie.articleCommande", { nom: article.denreeNom, format: article.format, quantite: article.commandee })}</option>)}
      </select>
      <label htmlFor="constat-livree">{t("synchronisation.saisie.quantiteLivree")}</label>
      <input id="constat-livree" type="number" inputMode="decimal" min="0" step="any" value={saisie.livree}
        onChange={(evenement) => { changer({ livree: evenement.target.value }); }} />
      <label className="case"><input type="checkbox" checked={saisie.estConforme}
        onChange={(evenement) => { changer({ estConforme: evenement.target.checked }); }} />{t("synchronisation.saisie.conforme")}</label>
    </>
  );
}

function ChampsRetour({ paquet, saisie, changer }: { readonly paquet: PaquetSite; readonly saisie: Saisie;
  readonly changer: (modification: Partial<Saisie>) => void }) {
  const { t, i18n } = useTranslation();
  return (
    <>
      <label htmlFor="constat-motif">{t("synchronisation.saisie.motif")}</label>
      <select id="constat-motif" value={saisie.motifId} onChange={(evenement) => { changer({ motifId: evenement.target.value }); }}>
        <option value="">{t("synchronisation.saisie.choisir")}</option>
        {paquet.motifsRetour.map((motif) => <option key={motif.id} value={motif.id}>
          {libelleTraduit(motif.libelles, i18n.language, motif.code)}</option>)}
      </select>
      <label htmlFor="constat-retournee">{t("synchronisation.saisie.quantiteRetournee")}</label>
      <input id="constat-retournee" type="number" inputMode="decimal" min="0" step="any" value={saisie.retournee}
        onChange={(evenement) => { changer({ retournee: evenement.target.value }); }} />
    </>
  );
}

function SelectionReception({ paquet, saisie, changer }: { readonly paquet: PaquetSite; readonly saisie: Saisie;
  readonly changer: (modification: Partial<Saisie>) => void }) {
  const { t } = useTranslation();
  return (
    <>
      <label htmlFor="constat-reception">{t("synchronisation.saisie.reception")}</label>
      <select id="constat-reception" value={saisie.commandeId} onChange={(evenement) => {
        const choisie = choisi(paquet.receptions, (candidate) => candidate.commandeId === evenement.target.value);
        changer({ commandeId: choisie.commandeId, denreeId: premierArticle(choisie) }); }}>
        {paquet.receptions.map((candidate) => <option key={candidate.commandeId} value={candidate.commandeId}>
          {t("synchronisation.saisie.receptionBon", { numero: candidate.numero, bon: candidate.numeroBonLivraison })}</option>)}
      </select>
    </>
  );
}

const VIERGE = { livree: "", estConforme: true, motifId: "", retournee: "" };

function constatDe(saisie: Saisie, reception: ReceptionPaquet) {
  const article = choisi(reception.articles, (candidat) => candidat.denreeId === saisie.denreeId);
  return { designation: `${reception.numero} — ${article.denreeNom}`, constat: { commandeId: reception.commandeId,
    denreeId: article.denreeId, quantiteLivree: Number(saisie.livree), estConforme: saisie.estConforme,
    motifRetourId: saisie.estConforme ? null : saisie.motifId,
    quantiteRetournee: saisie.estConforme || saisie.retournee === "" ? null : Number(saisie.retournee) } };
}

function FormulaireReception({ paquet, premiere }: { readonly paquet: PaquetSite; readonly premiere: ReceptionPaquet }) {
  const { t } = useTranslation();
  const saisir = useSaisirConstat();
  const [saisie, setSaisie] = useState<Saisie>({ commandeId: premiere.commandeId, denreeId: premierArticle(premiere), ...VIERGE });
  const [erreur, setErreur] = useState<string | null>(null);
  const reception = choisi(paquet.receptions, (candidate) => candidate.commandeId === saisie.commandeId);
  const changer = (modification: Partial<Saisie>) => { setSaisie({ ...saisie, ...modification }); };
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const probleme = erreurDe(saisie);
    setErreur(probleme);
    if (probleme === null) saisir.mutate(constatDe(saisie, reception), { onSuccess: () => { setSaisie({ ...saisie, ...VIERGE }); } });
  };
  return (
    <form aria-labelledby="titre-constat" onSubmit={soumettre} noValidate>
      <h3 id="titre-constat">{t("synchronisation.saisie.titreConstat")}</h3>
      <SelectionReception paquet={paquet} saisie={saisie} changer={changer} />
      <ChampsArticle reception={reception} saisie={saisie} changer={changer} />
      {!saisie.estConforme && <ChampsRetour paquet={paquet} saisie={saisie} changer={changer} />}
      {erreur !== null && <p className="erreur-champ" role="alert">{t(erreur)}</p>}
      <div className="actions"><button type="submit" disabled={saisir.isPending || reception.articles.length === 0}>
        {t("synchronisation.saisie.ajouterConstat")}</button></div>
    </form>
  );
}

/** Constat d'un article reçu, hors ligne (VF-10 sur tablette) : mis en file, rejoué au retour du réseau. */
export function FormulaireConstat({ paquet }: { readonly paquet: PaquetSite }) {
  const { t } = useTranslation();
  const [premiere] = paquet.receptions;
  if (premiere === undefined) return <p>{t("synchronisation.saisie.aucuneReception")}</p>;
  return <FormulaireReception paquet={paquet} premiere={premiere} />;
}
