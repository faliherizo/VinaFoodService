import { useId } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import type { LigneProduction, SaisieLigneProduction } from "../../domaine/modele/Production";
import type { RecommandationRepas } from "../../domaine/modele/Recommandation";
import { estAjustee, motifExige } from "../../domaine/regle/production";
import { recommandationDe, type MetsQuantifie } from "../../domaine/regle/recommandation";

type Champ = "planifiee" | "produite" | "servie" | "motifEcart";

interface Proprietes {
  readonly lignes: readonly SaisieLigneProduction[];
  readonly enregistrees: readonly LigneProduction[];
  readonly seuil: number;
  readonly erreur: unknown;
  readonly peutEnregistrer: boolean;
  readonly peutLireRecettes: boolean;
  readonly onChanger: (rang: number, champ: Champ, valeur: string) => void;
  readonly onRetirer: (rang: number) => void;
  /** Quantités recommandées (VF-18) ; `null` : colonne absente (sans permission de lire les prévisions). */
  readonly recommandation: RecommandationRepas | null;
  readonly onPourquoi: (nomMets: string, mets: MetsQuantifie, commande: HTMLElement) => void;
}

interface ProprietesChamp {
  readonly rang: number;
  readonly champ: Champ;
  readonly libelle: string;
  readonly valeur: string;
  readonly erreur: unknown;
  readonly onChanger: (valeur: string) => void;
}

/** Champ d'une cellule : nom accessible complet (« À produire, Pâté chinois, en portions »), erreur reliée par `aria-describedby`. */
function ChampCellule({ rang, champ, libelle, valeur, erreur, onChanger }: ProprietesChamp) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(`lignes[${String(rang)}].${champ}`) : undefined;
  const estQuantite = champ !== "motifEcart";
  return (
    <>
      <input id={id} aria-label={libelle} value={valeur} onChange={(evenement) => onChanger(evenement.target.value)}
        inputMode={estQuantite ? "decimal" : undefined} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? undefined : `${id}-erreur`} />
      {code !== undefined && <span id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</span>}
    </>
  );
}

function etatEcrit(enregistree: LigneProduction | undefined, seuil: number, t: ReturnType<typeof useTranslation>["t"]): string {
  if (enregistree === undefined) return t("production.journee.etat.nouveau");
  const etat = t(`production.journee.etat.${enregistree.etat}`);
  return estAjustee(enregistree, seuil) ? t("production.journee.etat.ajuste", { etat }) : etat;
}

/** Lecture seule : quantités et motif écrits, sans champ. */
function LigneLue({ ligne, enregistree, seuil }: { readonly ligne: SaisieLigneProduction; readonly enregistree: LigneProduction | undefined;
  readonly seuil: number }) {
  const { t } = useTranslation();
  return (
    <>
      <td data-libelle={t("production.journee.planifiee")}>{ligne.planifiee}</td>
      <td data-libelle={t("production.journee.produite")}>{ligne.produite || "—"}</td>
      <td data-libelle={t("production.journee.servie")}>{ligne.servie || "—"}</td>
      <td data-libelle={t("production.journee.etat.titre")}>{etatEcrit(enregistree, seuil, t)}</td>
      <td data-libelle={t("production.journee.motif")}>{ligne.motifEcart || "—"}</td>
    </>
  );
}

/** Cellule « Recommandé » : portions et explication, ou un tiret si la prévision n'a rien pu recommander. */
function CelluleRecommande({ ligne, mets, onPourquoi }: { readonly ligne: SaisieLigneProduction; readonly mets: MetsQuantifie | null;
  readonly onPourquoi: Proprietes["onPourquoi"] }) {
  const { t } = useTranslation();
  return (
    <td data-libelle={t("production.recommande.colonne")}>
      {mets === null ? "—" : (
        <>
          <span>{t("production.recommande.portions", { count: mets.quantite.portions })}</span>
          <button type="button" onClick={(evenement) => onPourquoi(ligne.nomMets, mets, evenement.currentTarget)}
            aria-label={t("production.recommande.pourquoiDe", { mets: ligne.nomMets })}>{t("production.recommande.pourquoi")}</button>
        </>
      )}
    </td>
  );
}

interface ProprietesLigne extends Omit<Proprietes, "lignes" | "enregistrees" | "peutLireRecettes" | "recommandation" | "onPourquoi"> {
  readonly ligne: SaisieLigneProduction;
  readonly rang: number;
  readonly enregistree: LigneProduction | undefined;
}

/** Saisie d'une ligne : le motif n'apparaît que lorsque l'écart dépasse le seuil du tenant (ou que le serveur l'exige). */
function LigneSaisie({ ligne, rang, enregistree, seuil, erreur, onChanger, onRetirer }: ProprietesLigne) {
  const { t } = useTranslation();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(`lignes[${String(rang)}].motifEcart`) : undefined;
  const motifVisible = motifExige(ligne, seuil) || code !== undefined || ligne.motifEcart !== "";
  const champ = (nom: Champ, cle: string) => (
    <ChampCellule rang={rang} champ={nom} valeur={ligne[nom]} erreur={erreur} onChanger={(valeur) => onChanger(rang, nom, valeur)}
      libelle={t(`production.journee.nom.${cle}`, { mets: ligne.nomMets })} />
  );
  const planifiee = champ("planifiee", "planifiee");
  const produite = champ("produite", "produite");
  const servie = champ("servie", "servie");
  const motif = champ("motifEcart", "motif");
  return (
    <>
      <td data-libelle={t("production.journee.planifiee")}>{planifiee}</td>
      <td data-libelle={t("production.journee.produite")}>{produite}</td>
      <td data-libelle={t("production.journee.servie")}>{servie}</td>
      <td data-libelle={t("production.journee.etat.titre")}>{etatEcrit(enregistree, seuil, t)}</td>
      <td data-libelle={t("production.journee.motif")}>
        {motifVisible ? motif : "—"}
        {enregistree === undefined && (
          <button type="button" onClick={() => onRetirer(rang)}>{t("production.journee.retirer", { mets: ligne.nomMets })}</button>
        )}
      </td>
    </>
  );
}

function EnteteProduction({ avecRecommande }: { readonly avecRecommande: boolean }) {
  const { t } = useTranslation();
  return (
    <thead>
      <tr>
        <th scope="col">{t("production.journee.mets")}</th>
        {avecRecommande && <th scope="col">{t("production.recommande.colonne")}</th>}
        <th scope="col">{t("production.journee.planifiee")}</th>
        <th scope="col">{t("production.journee.produite")}</th>
        <th scope="col">{t("production.journee.servie")}</th>
        <th scope="col">{t("production.journee.etat.titre")}</th>
        <th scope="col">{t("production.journee.motif")}</th>
      </tr>
    </thead>
  );
}

/**
 * Production d'un repas (VF-13) : mets, recommandé (VF-18), planifiée, produite, servie (en portions), état écrit et motif
 * d'écart. Une carte par mets sur un écran étroit (les cellules portent leur libellé).
 */
export function TableauProduction({ lignes, enregistrees, seuil, erreur, peutEnregistrer, peutLireRecettes, onChanger, onRetirer,
  recommandation, onPourquoi }: Proprietes) {
  const { t } = useTranslation();
  if (lignes.length === 0) return <p>{t("production.journee.aucunMets")}</p>;
  return (
    <table className="tableau-production">
      <caption>{t("production.journee.legende", { seuil })}</caption>
      <EnteteProduction avecRecommande={recommandation !== null} />
      <tbody>
        {lignes.map((ligne, rang) => {
          const enregistree = enregistrees.find((candidate) => candidate.recetteId === ligne.recetteId);
          return (
            <tr key={ligne.recetteId}>
              <th scope="row">
                <span>{ligne.nomMets}</span>
                {peutLireRecettes && (
                  <Link to={`/planification/recettes/${encodeURIComponent(ligne.recetteId)}`}>
                    {t("production.journee.ouvrirRecette", { mets: ligne.nomMets })}
                  </Link>
                )}
              </th>
              {recommandation !== null && (
                <CelluleRecommande ligne={ligne} mets={recommandationDe(recommandation, ligne.recetteId)} onPourquoi={onPourquoi} />
              )}
              {peutEnregistrer
                ? <LigneSaisie ligne={ligne} rang={rang} enregistree={enregistree} seuil={seuil} erreur={erreur} onChanger={onChanger}
                  onRetirer={onRetirer} peutEnregistrer />
                : <LigneLue ligne={ligne} enregistree={enregistree} seuil={seuil} />}
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}
