import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { basculer, deplacer, ordreInitial, type OrdreIndicateurs } from "../../domaine/regle/ordreIndicateurs";

interface Proprietes {
  /** Nom des champs transmis, un par indicateur retenu, dans l'ordre d'affichage. */
  readonly nom: string;
  readonly disponibles: readonly string[];
  readonly initiaux: readonly string[];
  /** Codes d'erreur du groupe, dits sous la légende et reliés à chaque case (WCAG 3.3.1). */
  readonly codes: readonly string[];
}

type Ecart = -1 | 1;

/** Commande qui garde le focus après un déplacement : la même, sauf à une extrémité où elle est désactivée. */
function commandeApres(position: number, total: number, ecart: Ecart): Ecart {
  const estAuBout = (position === 0 && ecart === -1) || (position === total - 1 && ecart === 1);
  if (!estAuBout) return ecart;
  return ecart === 1 ? -1 : 1;
}

/** État de l'ordre, annonce polie du dernier changement et focus rendu à la commande du même indicateur. */
function useOrdreIndicateurs(disponibles: readonly string[], initiaux: readonly string[]) {
  const { t } = useTranslation();
  const [ordre, setOrdre] = useState<OrdreIndicateurs>(() => ordreInitial(disponibles, initiaux));
  const [annonce, setAnnonce] = useState("");
  const commandes = useRef(new Map<string, HTMLButtonElement>());
  const aFocaliser = useRef<string | null>(null);
  useEffect(() => {
    if (aFocaliser.current === null) return;
    commandes.current.get(aFocaliser.current)?.focus();
    aFocaliser.current = null;
  });
  const libelle = (code: string) => t(`configuration.indicateur.${code}`);
  const deplacerA = (code: string, rang: number, ecart: Ecart) => {
    const retenus = deplacer(ordre.retenus, rang, ecart);
    const position = rang + ecart;
    setOrdre({ ...ordre, retenus });
    setAnnonce(t("configuration.profil.deplace", { nom: libelle(code), position: position + 1, total: retenus.length }));
    aFocaliser.current = `${code}${String(commandeApres(position, retenus.length, ecart))}`;
  };
  const cocher = (code: string) => {
    const suivant = basculer(disponibles, ordre, code);
    setOrdre(suivant);
    const total = suivant.retenus.length;
    setAnnonce(suivant.retenus.includes(code) ? t("configuration.profil.retenu", { nom: libelle(code), position: total, total })
      : t("configuration.profil.retire", { nom: libelle(code) }));
  };
  const commande = (code: string, ecart: Ecart) => (element: HTMLButtonElement | null) => {
    if (element === null) commandes.current.delete(`${code}${String(ecart)}`);
    else commandes.current.set(`${code}${String(ecart)}`, element);
  };
  return { ordre, annonce, libelle, deplacerA, cocher, commande };
}

/**
 * Indicateurs d'un profil et leur ordre d'affichage (VF-56) : cases à cocher, puis « Monter » et « Descendre » pour chaque indicateur
 * retenu. Chaque changement est annoncé poliment (position sur le total) et le focus reste sur la commande du même indicateur, ou
 * passe à l'autre commande quand l'indicateur atteint une extrémité. L'ordre part dans des champs cachés, dans l'ordre affiché.
 */
export function ChoixIndicateursOrdonnes({ nom, disponibles, initiaux, codes }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const { ordre, annonce, libelle, deplacerA, cocher, commande } = useOrdreIndicateurs(disponibles, initiaux);
  const erreurs = codes.length > 0 ? codes.map((code) => `${id}-${code}`).join(" ") : undefined;
  const caseACocher = (code: string, estCochee: boolean) => (
    <label className="case">
      <input type="checkbox" checked={estCochee} onChange={() => { cocher(code); }} aria-invalid={codes.length > 0}
        aria-describedby={erreurs} />
      {libelle(code)}
    </label>
  );
  const bouton = (code: string, rang: number, ecart: Ecart) => (
    <button type="button" ref={commande(code, ecart)} disabled={rang + ecart < 0 || rang + ecart >= ordre.retenus.length}
      onClick={() => { deplacerA(code, rang, ecart); }}>
      {t(ecart === -1 ? "configuration.tableau.monter" : "configuration.tableau.descendre", { nom: libelle(code) })}
    </button>
  );
  return (
    <fieldset className="champ-formulaire">
      <legend>{t("configuration.profil.indicateurs")}</legend>
      <p>{t("configuration.profil.aideOrdre")}</p>
      {codes.map((code) => <p key={code} id={`${id}-${code}`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>)}
      {ordre.retenus.length > 0 && (
        <ol className="composition">
          {ordre.retenus.map((code, rang) => (
            <li key={code}>
              {caseACocher(code, true)}
              <input type="hidden" name={nom} value={code} />
              <div className="actions">{bouton(code, rang, -1)}{bouton(code, rang, 1)}</div>
            </li>
          ))}
        </ol>
      )}
      {ordre.autres.map((code) => <div key={code}>{caseACocher(code, false)}</div>)}
      <p className="visuellement-masque" aria-live="polite">{annonce}</p>
    </fieldset>
  );
}
