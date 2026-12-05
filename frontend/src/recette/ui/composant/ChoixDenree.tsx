import { useId, useRef, useState, type KeyboardEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { RECHERCHE_MINIMALE, useDenreesProposees } from "../../application/cas-utilisation/useRecette";
import type { DenreeChoisie, DenreeProposee } from "../../domaine/modele/Recette";

interface Proprietes {
  readonly rang: number;
  /** Nom accessible du bouton ; par défaut, celui de l'ingrédient du rang (« Choisir la denrée de l'ingrédient 2 »). */
  readonly nom?: string;
  readonly denree: DenreeChoisie | null;
  readonly onChoisir: (denree: DenreeProposee) => void;
}

interface ProprietesResultats {
  readonly recherche: string;
  readonly onChoisir: (denree: DenreeProposee) => void;
}

/** Résultats de la recherche, annoncés par leur nombre ; chaque denrée est un bouton nommé par son nom et son code. */
function Resultats({ recherche, onChoisir }: ProprietesResultats) {
  const { t } = useTranslation();
  const denrees = useDenreesProposees(recherche);
  const annonce = recherche.trim().length < RECHERCHE_MINIMALE ? t("recette.brouillon.denree.tropCourt")
    : denrees.isSuccess ? t("recette.brouillon.denree.resultats", { count: denrees.data.length }) : t("commun.chargement");
  return (
    <>
      <p role="status">{denrees.isError ? "" : annonce}</p>
      {denrees.isError && <AlerteErreur erreur={denrees.error} />}
      {denrees.isSuccess && denrees.data.length === 0 && <p>{t("recette.brouillon.denree.aucune")}</p>}
      {denrees.isSuccess && denrees.data.length > 0 && (
        <ul className="liste-recette resultats-denrees">
          {denrees.data.map((denree) => (
            <li key={denree.id}>
              <button type="button" onClick={() => { onChoisir(denree); }}>
                {t("recette.brouillon.denree.option", { nom: denree.nom, code: denree.code })}
              </button>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

/** Denrée de la ligne : aucune, retirée du catalogue (reprise sans nom), ou « nom — code ». */
function libelleChoisie(denree: DenreeChoisie | null, t: ReturnType<typeof useTranslation>["t"]): string {
  if (denree === null) return t("recette.brouillon.ingredient.aucuneDenree");
  if (denree.nom === "") return t("recette.ingredients.denreeRetiree");
  return t("recette.brouillon.denree.option", { nom: denree.nom, code: denree.code });
}

/** Entrée dans la recherche : elle cherche déjà à la frappe, et n'envoie jamais le formulaire du brouillon. */
function empecherEnvoi(evenement: KeyboardEvent<HTMLInputElement>): void {
  if (evenement.key === "Enter") evenement.preventDefault();
}

/**
 * Choix de la denrée d'un ingrédient par recherche (CA-15) : un bouton déplie, dans le flux, un champ de recherche (dès deux
 * caractères) et ses résultats ; le choix replie la zone et rend le focus au bouton.
 */
export function ChoixDenree({ rang, nom, denree, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const bouton = useRef<HTMLButtonElement>(null);
  const [estOuvert, setEstOuvert] = useState(false);
  const [recherche, setRecherche] = useState("");
  const choisir = (choisie: DenreeProposee) => {
    onChoisir(choisie);
    setEstOuvert(false);
    bouton.current?.focus();
  };
  return (
    <div className="choix-denree">
      <p className="denree-choisie">{libelleChoisie(denree, t)}</p>
      <button type="button" ref={bouton} aria-expanded={estOuvert} aria-controls={`${id}-zone`}
        aria-label={nom ?? t("recette.brouillon.ingredient.nomChoisir", { rang })} onClick={() => { setEstOuvert(!estOuvert); }}>
        {t("recette.brouillon.ingredient.choisir")}
      </button>
      <div id={`${id}-zone`} hidden={!estOuvert} className="zone-recherche-denree">
        {estOuvert && (
          <>
            <div className="champ">
              <label htmlFor={`${id}-recherche`}>{t("recette.brouillon.denree.recherche")}</label>
              <p id={`${id}-aide`}>{t("recette.brouillon.denree.aide")}</p>
              <input id={`${id}-recherche`} type="search" value={recherche} aria-describedby={`${id}-aide`}
                onChange={(evenement) => { setRecherche(evenement.target.value); }} onKeyDown={empecherEnvoi} />
            </div>
            <Resultats recherche={recherche} onChoisir={choisir} />
          </>
        )}
      </div>
    </div>
  );
}
