import { useId, useRef, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useTransitionCycle } from "../../application/cas-utilisation/useComposition";
import type { CommentaireCellule, ReferenceMenu } from "../../domaine/modele/Composition";
import type { Cycle } from "../../domaine/modele/Cycle";
import { libelleDe } from "../../domaine/regle/composition";
import { ChampControle } from "../composant/ChampControle";

interface Proprietes {
  readonly cycle: Cycle;
  /** Types de repas du tenant : une cellule commentée est le repas d'un jour du cycle. */
  readonly typesRepas: readonly ReferenceMenu[];
  readonly onFermer: () => void;
}

/** Cellule commentée telle que saisie ; `cle` distingue les lignes à l'écran. */
interface SaisieCellule {
  readonly cle: number;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly commentaire: string;
}

/** Code d'erreur du serveur sur un champ, s'il y en a un. */
function erreurDuChamp(erreur: unknown, champ: string): string | undefined {
  return erreur instanceof ErreurApi ? erreur.erreurDuChamp(champ) : undefined;
}

interface ProprietesLigne {
  readonly cycle: Cycle;
  readonly typesRepas: readonly ReferenceMenu[];
  readonly cellule: SaisieCellule;
  readonly rang: number;
  readonly erreur: unknown;
  readonly onChanger: (cellule: SaisieCellule) => void;
  readonly onRetirer: () => void;
}

/** Une cellule commentée : jour du cycle, type de repas en vigueur, commentaire ; « Retirer » la nomme par son rang. */
function LigneCellule({ cycle, typesRepas, cellule, rang, erreur, onChanger, onRetirer }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const champ = (nom: string) => `commentaires[${String(rang)}].${nom}`;
  const code = erreurDuChamp(erreur, `commentaires[${String(rang)}]`);
  const jours = Array.from({ length: cycle.dureeJours }, (_, index) => index + 1);
  return (
    <li>
      <fieldset className="cellule-retour">
        <legend>{t("menu.retour.cellule", { rang: rang + 1 })}</legend>
        <ChampControle libelle={t("menu.retour.jour")} chemin={champ("jour")} erreur={erreur} t={t}>
          {(id, description, invalide) => (
            <select id={id} value={cellule.jour} aria-describedby={description} aria-invalid={invalide}
              onChange={(evenement) => onChanger({ ...cellule, jour: evenement.currentTarget.value })}>
              {jours.map((jour) => <option key={jour} value={String(jour)}>{t("menu.grille.jour", { jour })}</option>)}
            </select>
          )}
        </ChampControle>
        <ChampControle libelle={t("menu.retour.typeRepas")} chemin={champ("typeRepasId")} erreur={erreur} t={t}>
          {(id, description, invalide) => (
            <select id={id} value={cellule.typeRepasId} aria-describedby={description} aria-invalid={invalide}
              onChange={(evenement) => onChanger({ ...cellule, typeRepasId: evenement.currentTarget.value })}>
              {typesRepas.map((type) => <option key={type.id} value={type.id}>{libelleDe(typesRepas, type.id, i18n.language)}</option>)}
            </select>
          )}
        </ChampControle>
        <ChampControle libelle={t("menu.retour.commentaireCellule")} chemin={champ("commentaire")} erreur={erreur} t={t}>
          {(id, description, invalide) => (
            <textarea id={id} rows={2} value={cellule.commentaire} aria-describedby={description} aria-invalid={invalide}
              onChange={(evenement) => onChanger({ ...cellule, commentaire: evenement.currentTarget.value })} />
          )}
        </ChampControle>
        {code !== undefined && <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        <div className="actions">
          <button type="button" onClick={onRetirer}>{t("menu.retour.retirerCellule", { rang: rang + 1 })}</button>
        </div>
      </fieldset>
    </li>
  );
}

/** Commentaires saisis, prêts à l'envoi : le jour en nombre (le serveur juge s'il est dans le cycle). */
function cellulesEnvoyees(cellules: readonly SaisieCellule[]): readonly CommentaireCellule[] {
  return cellules.map((cellule) => ({ jour: Number(cellule.jour), typeRepasId: cellule.typeRepasId, commentaire: cellule.commentaire }));
}

interface ProprietesCellules {
  readonly cycle: Cycle;
  /** Types de repas en vigueur : une cellule en reçoit un. */
  readonly typesRepas: readonly ReferenceMenu[];
  readonly cellules: readonly SaisieCellule[];
  readonly erreur: unknown;
  readonly onChanger: (cellules: readonly SaisieCellule[]) => void;
  /** Ajoute une cellule sur ce type de repas. */
  readonly onAjouter: (typeRepasId: string) => void;
}

/**
 * Commentaires par repas (VF-90) : une ligne par cellule commentée, ajout (sur le premier type de repas en vigueur ; aucun ajout sans
 * type en vigueur), retrait par ligne. La borne de 100 est publiée par l'aide et vérifiée par le serveur.
 */
function SectionCellules({ cycle, typesRepas, cellules, erreur, onChanger, onAjouter }: ProprietesCellules) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreurDuChamp(erreur, "commentaires");
  const premier = typesRepas[0];
  return (
    <section aria-labelledby={`${id}-cellules`}>
      <h3 id={`${id}-cellules`}>{t("menu.retour.cellules")}</h3>
      <p>{t("menu.retour.aideCellules")}</p>
      {cellules.length > 0 && (
        <ol className="cellules-retour">
          {cellules.map((cellule, rang) => (
            <LigneCellule key={cellule.cle} cycle={cycle} typesRepas={typesRepas} cellule={cellule} rang={rang} erreur={erreur}
              onChanger={(changee) => onChanger(cellules.map((autre) => (autre.cle === cellule.cle ? changee : autre)))}
              onRetirer={() => onChanger(cellules.filter((autre) => autre.cle !== cellule.cle))} />
          ))}
        </ol>
      )}
      {code !== undefined && <p className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      {premier !== undefined && (
        <div className="actions">
          <button type="button" onClick={() => onAjouter(premier.id)}>{t("menu.retour.ajouterCellule")}</button>
        </div>
      )}
    </section>
  );
}

/** Le serveur a nommé un champ du formulaire : l'erreur est écrite sous ce champ, pas dans une alerte. */
function estUneErreurDeChamp(erreur: unknown): boolean {
  return erreur instanceof ErreurApi && erreur.erreurs.some((detail) => detail.champ === "commentaire" || detail.champ.startsWith("commentaires"));
}

/**
 * Retour du cycle soumis (gestion de contrats, ADR 0120) : un commentaire général, ou des commentaires par cellule — le repas d'un
 * jour du cycle — que l'auteur relit dans la grille (VF-90) ; au moins l'un des deux, chacun de 1 à 2 000 caractères, sur la version lue.
 */
export function ModaleRetour({ cycle, typesRepas, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const retour = useTransitionCycle(cycle.id);
  const [cellules, setCellules] = useState<readonly SaisieCellule[]>([]);
  const prochaineCle = useRef(0);
  const enVigueur = typesRepas.filter((type) => type.estEnVigueur);
  const code = erreurDuChamp(retour.error, "commentaire");
  const ajouter = (typeRepasId: string) => {
    prochaineCle.current += 1;
    setCellules([...cellules, { cle: prochaineCle.current, jour: "1", typeRepasId, commentaire: "" }]);
  };
  const envoyer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const commentaire = valeurDuChamp(new FormData(evenement.currentTarget), "commentaire");
    retour.mutate({ nature: "retour", version: cycle.version, retour: { commentaire, cellules: cellulesEnvoyees(cellules) } },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("menu.retour.titre", { nom: cycle.nom })} onFermer={onFermer}>
      <form onSubmit={envoyer} noValidate>
        <div className="champ">
          <label htmlFor={id}>{t("menu.retour.commentaire")}</label>
          <p id={`${id}-aide`}>{t("menu.retour.aide")}</p>
          <textarea id={id} name="commentaire" rows={4} aria-invalid={code !== undefined}
            aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
          {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
        </div>
        <SectionCellules cycle={cycle} typesRepas={enVigueur} cellules={cellules} erreur={retour.error} onChanger={setCellules}
          onAjouter={ajouter} />
        {retour.error !== null && !estUneErreurDeChamp(retour.error) && <AlerteErreur erreur={retour.error} />}
        <div className="actions">
          <button type="submit" disabled={retour.isPending}>{t("menu.retour.envoyer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
