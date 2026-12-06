import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useComposerRepas, useMets } from "../../application/cas-utilisation/useComposition";
import type { ReferencesMenu } from "../../domaine/modele/Composition";
import type { Cycle } from "../../domaine/modele/Cycle";
import { CHOIX_MAXIMUM, deplacer, libelleDe, repasDe } from "../../domaine/regle/composition";
import { FiltreTypePlat } from "../composant/FiltreTypePlat";

interface Proprietes {
  readonly cycle: Cycle;
  readonly jour: number;
  readonly typeRepasId: string;
  readonly references: ReferencesMenu;
  readonly onRecharger: () => void;
  readonly enRechargement: boolean;
  readonly onFermer: () => void;
}

interface Choix {
  readonly id: string;
  readonly nom: string;
}

interface ProprietesListe {
  readonly choix: readonly Choix[];
  readonly erreur: unknown;
  readonly onChanger: (choix: readonly Choix[]) => void;
}

/** Choix courants dans l'ordre servi : monter, descendre, retirer par boutons (aucun glisser-déposer, 2.5.7). */
function ListeChoix({ choix, erreur, onChanger }: ProprietesListe) {
  const { t } = useTranslation();
  if (choix.length === 0) return <p>{t("menu.choix.aucun")}</p>;
  return (
    <ol className="composition" aria-label={t("menu.choix.liste")}>
      {choix.map((element, rang) => {
        const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(`choix[${String(rang)}]`) : undefined;
        return (
          <li key={element.id}>
            <span>{element.nom}</span>
            {code !== undefined && <span className="erreur-champ">{t(`commun.erreur.${code}`)}</span>}
            <span className="actions">
              <button type="button" disabled={rang === 0} onClick={() => onChanger(deplacer(choix, rang, -1))}>
                {t("menu.choix.monter", { nom: element.nom })}
              </button>
              <button type="button" disabled={rang === choix.length - 1} onClick={() => onChanger(deplacer(choix, rang, 1))}>
                {t("menu.choix.descendre", { nom: element.nom })}
              </button>
              <button type="button" onClick={() => onChanger(choix.filter((autre) => autre.id !== element.id))}>
                {t("menu.choix.retirer", { nom: element.nom })}
              </button>
            </span>
          </li>
        );
      })}
    </ol>
  );
}

interface ProprietesAjout {
  readonly references: ReferencesMenu;
  readonly choix: readonly Choix[];
  readonly onAjouter: (choix: Choix) => void;
}

/** Mets du bottin, par type de plat et par page ; un mets déjà choisi ne se propose plus, ni au-delà de 8 choix. */
function AjoutMets({ references, choix, onAjouter }: ProprietesAjout) {
  const { t } = useTranslation();
  const [typePlatId, setTypePlatId] = useState("");
  const [page, setPage] = useState(1);
  const mets = useMets(typePlatId, page);
  const estPlein = choix.length >= CHOIX_MAXIMUM;
  return (
    <fieldset>
      <legend>{t("menu.choix.ajouter")}</legend>
      <FiltreTypePlat typesPlat={references.typesPlat} valeur={typePlatId} onChanger={(type) => { setTypePlatId(type); setPage(1); }} />
      {estPlein && <p>{t("menu.choix.plein", { maximum: CHOIX_MAXIMUM })}</p>}
      {mets.isPending && <p role="status">{t("commun.chargement")}</p>}
      {mets.isError && <AlerteErreur erreur={mets.error} />}
      {mets.data !== undefined && (
        <>
          {mets.data.elements.length === 0 ? <p>{t("menu.choix.aucunMets")}</p> : (
            <ul className="liste-actions">
              {mets.data.elements.map((element) => (
                <li key={element.id}>
                  <button type="button" disabled={estPlein || choix.some((autre) => autre.id === element.id)}
                    onClick={() => onAjouter({ id: element.id, nom: element.nom })}>
                    {t("menu.choix.ajouterMets", { nom: element.nom })}
                  </button>
                </li>
              ))}
            </ul>
          )}
          <Pagination page={mets.data.page} totalPages={mets.data.totalPages} onChanger={setPage} />
        </>
      )}
    </fieldset>
  );
}

/** Erreur hors des champs : conflit de version (relire sans effacer la saisie), sinon le refus annoncé par son code. */
function ErreurComposition({ erreur, onRecharger, enRechargement }: { readonly erreur: Error; readonly onRecharger: () => void;
  readonly enRechargement: boolean }) {
  if (erreur instanceof ErreurApi && erreur.conflit !== null) {
    return <AlerteConflitVersion conflit={erreur.conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  }
  return <AlerteErreur erreur={erreur} />;
}

/**
 * Modale « Choix du repas » (EF-18, EF-27) : choix du repas dans l'ordre servi (au plus 8), ajout depuis le bottin, motif
 * facultatif ; l'enregistrement remplace le repas sur la version lue, et le remplacement est tracé.
 */
export function ModaleChoixRepas({ cycle, jour, typeRepasId, references, onRecharger, enRechargement, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const composition = useComposerRepas(cycle.id);
  const initiaux = (repasDe(cycle.repas, jour, typeRepasId)?.choix ?? [])
    .map((mets) => ({ id: mets.id, nom: mets.nom ?? t("menu.grille.metsInactif") }));
  const [choix, setChoix] = useState<readonly Choix[]>(initiaux);
  const repas = libelleDe(references.typesRepas, typeRepasId, i18n.language);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const motif = valeurDuChamp(new FormData(evenement.currentTarget), "motif");
    composition.mutate({ saisie: { jour, typeRepasId, choix: choix.map((element) => element.id), motif }, version: cycle.version },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("menu.choix.titre", { repas, jour })} onFermer={onFermer}>
      <p>{t("menu.choix.explication")}</p>
      <ListeChoix choix={choix} erreur={composition.error} onChanger={setChoix} />
      <AjoutMets references={references} choix={choix} onAjouter={(ajout) => setChoix([...choix, ajout])} />
      <form onSubmit={enregistrer} noValidate>
        <ChampFormulaire libelle={t("menu.choix.motif")} aide={t("menu.choix.aideMotif")} nom="motif" erreur={composition.error} />
        {composition.error !== null && (
          <ErreurComposition erreur={composition.error} enRechargement={enRechargement}
            onRecharger={() => { onRecharger(); composition.reset(); }} />
        )}
        <div className="actions">
          <button type="submit" disabled={composition.isPending}>{t("menu.choix.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
