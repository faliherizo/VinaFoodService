import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { LigneEtape } from "../../domaine/modele/Recette";
import { deplacer, remplacer, retirer, type FabriqueCle } from "../../domaine/regle/lignesBrouillon";
import { BoutonsLigne } from "./BoutonsLigne";
import { ListeErreursGroupe } from "./ListeErreursGroupe";

interface Proprietes {
  readonly lignes: readonly LigneEtape[];
  readonly erreur: unknown;
  readonly cle: FabriqueCle;
  readonly onChanger: (lignes: readonly LigneEtape[]) => void;
}

/** Étapes numérotées dans l'ordre (CA-9) : ajoutées, retirées, réordonnées par boutons. */
export function SaisieEtapes({ lignes, erreur, cle, onChanger }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <section aria-labelledby={`${id}-titre`}>
      <h2 id={`${id}-titre`}>{t("recette.brouillon.section.etapes")}</h2>
      <ListeErreursGroupe erreur={erreur} champ="etapes" id={`${id}-erreurs`} />
      {lignes.length === 0 && <p>{t("recette.brouillon.etape.aucune")}</p>}
      <ol className="liste-recette etapes-saisie">
        {lignes.map((ligne, rang) => (
          <li key={ligne.cle} className="ligne-saisie">
            <div className="champ">
              <label htmlFor={`${id}-${ligne.cle}`}>{t("recette.brouillon.etape.libelle", { rang: rang + 1 })}</label>
              <textarea id={`${id}-${ligne.cle}`} value={ligne.texte}
                onChange={(evenement) => { onChanger(remplacer(lignes, rang, { ...ligne, texte: evenement.target.value })); }} />
            </div>
            <BoutonsLigne rang={rang} nombre={lignes.length} onDeplacer={(decalage) => { onChanger(deplacer(lignes, rang, decalage)); }}
              onRetirer={() => { onChanger(retirer(lignes, rang)); }}
              noms={{ monter: t("recette.brouillon.etape.nomMonter", { rang: rang + 1 }),
                descendre: t("recette.brouillon.etape.nomDescendre", { rang: rang + 1 }),
                retirer: t("recette.brouillon.etape.nomRetirer", { rang: rang + 1 }) }} />
          </li>
        ))}
      </ol>
      <div className="actions">
        <button type="button" onClick={() => { onChanger([...lignes, { cle: cle(), texte: "" }]); }}>{t("recette.brouillon.etape.ajouter")}</button>
      </div>
    </section>
  );
}
