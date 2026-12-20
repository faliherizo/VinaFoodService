import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { useSaisirConstat } from "../../application/cas-utilisation/useSynchronisation";
import type { AnnoncePaquet, ArticlePaquet, PaquetSite, ReceptionPaquet } from "../../domaine/modele/Synchronisation";
import { estLotValide, texteOuNul, valeursProposees } from "../../domaine/regle/constatHorsLigne";
import { choisi, premierArticle } from "../../domaine/regle/synchronisation";

interface Saisie {
  readonly commandeId: string;
  readonly denreeId: string;
  readonly livree: string;
  readonly estConforme: boolean;
  readonly motifId: string;
  readonly retournee: string;
  readonly peremption: string;
  readonly numeroLot: string;
}

function erreurDe(saisie: Saisie): string | null {
  if (saisie.livree.trim() === "" || Number(saisie.livree) < 0) return "synchronisation.saisie.quantiteRequise";
  if (!saisie.estConforme && saisie.motifId === "") return "synchronisation.saisie.motifRequis";
  return estLotValide(saisie.numeroLot) ? null : "synchronisation.saisie.lotInvalide";
}

/** Article choisi dans la réception, `undefined` si elle n'en attend aucun. */
function articleDe(reception: ReceptionPaquet, denreeId: string): ArticlePaquet | undefined {
  return reception.articles.find((article) => article.denreeId === denreeId);
}

/** Saisie d'un article tout juste choisi : ce que l'avis annonce s'il est encore à constater, rien sinon (VF-55). */
function saisieDeLArticle(reception: ReceptionPaquet, denreeId: string): Pick<Saisie, "denreeId" | "livree" | "peremption" | "numeroLot"> {
  return { denreeId, ...valeursProposees(articleDe(reception, denreeId)) };
}

/** Mention de l'avis qui fonde la proposition et, pour une substitution annoncée, l'article livré à la place. */
function MentionAvis({ annonce }: { readonly annonce: AnnoncePaquet }) {
  const { t } = useTranslation();
  return (
    <div className="proposition-avis">
      <p>{t("synchronisation.saisie.proposeParAvis", { numero: annonce.numeroAvis })}</p>
      {annonce.codeSubstitut !== null && <p>{t("synchronisation.saisie.substitutionAnnoncee", { code: annonce.codeSubstitut })}</p>}
    </div>
  );
}

/** Date de péremption et numéro de lot du fournisseur inscrits (VF-55), facultatifs. */
function ChampsTracabilite({ saisie, changer }: { readonly saisie: Saisie; readonly changer: (modification: Partial<Saisie>) => void }) {
  const { t } = useTranslation();
  return (
    <>
      <label htmlFor="constat-peremption">{t("synchronisation.saisie.peremption")}</label>
      <input id="constat-peremption" type="date" value={saisie.peremption}
        onChange={(evenement) => { changer({ peremption: evenement.target.value }); }} />
      <label htmlFor="constat-lot">{t("synchronisation.saisie.numeroLot")}</label>
      <p id="constat-lot-aide">{t("synchronisation.saisie.aideNumeroLot")}</p>
      <input id="constat-lot" type="text" maxLength={40} aria-describedby="constat-lot-aide" value={saisie.numeroLot}
        onChange={(evenement) => { changer({ numeroLot: evenement.target.value }); }} />
    </>
  );
}

function ChampsArticle({ reception, saisie, changer }: { readonly reception: ReceptionPaquet; readonly saisie: Saisie;
  readonly changer: (modification: Partial<Saisie>) => void }) {
  const { t } = useTranslation();
  return (
    <>
      <label htmlFor="constat-article">{t("synchronisation.saisie.article")}</label>
      <select id="constat-article" value={saisie.denreeId}
        onChange={(evenement) => { changer(saisieDeLArticle(reception, evenement.target.value)); }}>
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
        changer({ commandeId: choisie.commandeId, ...saisieDeLArticle(choisie, premierArticle(choisie)) }); }}>
        {paquet.receptions.map((candidate) => <option key={candidate.commandeId} value={candidate.commandeId}>
          {t("synchronisation.saisie.receptionBon", { numero: candidate.numero, bon: candidate.numeroBonLivraison })}</option>)}
      </select>
    </>
  );
}

const VIERGE = { livree: "", estConforme: true, motifId: "", retournee: "", peremption: "", numeroLot: "" };

function constatDe(saisie: Saisie, reception: ReceptionPaquet) {
  const article = choisi(reception.articles, (candidat) => candidat.denreeId === saisie.denreeId);
  return { designation: `${reception.numero} — ${article.denreeNom}`, constat: { commandeId: reception.commandeId,
    denreeId: article.denreeId, quantiteLivree: Number(saisie.livree), estConforme: saisie.estConforme,
    motifRetourId: saisie.estConforme ? null : saisie.motifId,
    quantiteRetournee: saisie.estConforme || saisie.retournee === "" ? null : Number(saisie.retournee),
    peremptionLe: texteOuNul(saisie.peremption), numeroLot: texteOuNul(saisie.numeroLot) } };
}

function FormulaireReception({ paquet, premiere }: { readonly paquet: PaquetSite; readonly premiere: ReceptionPaquet }) {
  const { t } = useTranslation();
  const saisir = useSaisirConstat();
  const [saisie, setSaisie] = useState<Saisie>({ ...VIERGE, commandeId: premiere.commandeId,
    ...saisieDeLArticle(premiere, premierArticle(premiere)) });
  const [erreur, setErreur] = useState<string | null>(null);
  const reception = choisi(paquet.receptions, (candidate) => candidate.commandeId === saisie.commandeId);
  const changer = (modification: Partial<Saisie>) => { setSaisie({ ...saisie, ...modification }); };
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const probleme = erreurDe(saisie);
    setErreur(probleme);
    if (probleme === null) saisir.mutate(constatDe(saisie, reception), { onSuccess: () => { setSaisie({ ...saisie, ...VIERGE }); } });
  };
  const article = articleDe(reception, saisie.denreeId);
  const annonce = article?.livree === null ? article.annonce ?? null : null;
  return (
    <form aria-labelledby="titre-constat" onSubmit={soumettre} noValidate>
      <h3 id="titre-constat">{t("synchronisation.saisie.titreConstat")}</h3>
      <SelectionReception paquet={paquet} saisie={saisie} changer={changer} />
      {annonce !== null && <MentionAvis annonce={annonce} />}
      <ChampsArticle reception={reception} saisie={saisie} changer={changer} />
      {!saisie.estConforme && <ChampsRetour paquet={paquet} saisie={saisie} changer={changer} />}
      <ChampsTracabilite saisie={saisie} changer={changer} />
      {erreur !== null && <p className="erreur-champ" role="alert">{t(erreur)}</p>}
      <div className="actions"><button type="submit" disabled={saisir.isPending || reception.articles.length === 0}>
        {t("synchronisation.saisie.ajouterConstat")}</button></div>
    </form>
  );
}

/**
 * Constat d'un article reçu, hors ligne (VF-10 sur tablette) : mis en file, rejoué au retour du réseau. Ce que l'avis de livraison
 * annonce est proposé comme en ligne (VF-55) ; la date de péremption et le lot du fournisseur sont rejoués avec le constat.
 */
export function FormulaireConstat({ paquet }: { readonly paquet: PaquetSite }) {
  const { t } = useTranslation();
  const [premiere] = paquet.receptions;
  if (premiere === undefined) return <p>{t("synchronisation.saisie.aucuneReception")}</p>;
  return <FormulaireReception paquet={paquet} premiere={premiere} />;
}
