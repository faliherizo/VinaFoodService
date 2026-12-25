import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useTransitionCommande } from "../../application/cas-utilisation/useCommandes";
import type { Commande, LigneCommande } from "../../domaine/modele/Commande";
import { lignesAvenant, motifCycle } from "../../domaine/regle/commandes";

const INVALIDE = "commun.validation.invalide";
const MOTIF_INVALIDE = "approvisionnement.avenant.motif-invalide";
const QUANTITE_INVALIDE = "approvisionnement.commande.quantite-invalide";

/** Champ de la nouvelle quantité d'une ligne, la quantité en vigueur écrite à côté ; l'erreur des lignes, s'il y en a une, le décrit. */
function ChampLigne({ ligne, erreur }: { readonly ligne: LigneCommande; readonly erreur: string | undefined }) {
  const { t, i18n } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("approvisionnement.cycle.avenant.quantite", { denree: ligne.denree })}</label>
      <p id={`${id}-actuelle`}>{t("approvisionnement.cycle.avenant.actuelle", { quantite: formaterNombre(ligne.quantite, i18n.language),
        format: ligne.format })}</p>
      <input id={id} name={`ligne-${ligne.denreeId}`} inputMode="decimal" defaultValue={String(ligne.quantite)}
        aria-describedby={erreur === undefined ? `${id}-actuelle` : `${id}-actuelle ${erreur}`} aria-invalid={erreur !== undefined} />
    </div>
  );
}

/** Saisies des lignes, par denrée. */
function saisies(formulaire: FormData, lignes: readonly LigneCommande[]): Record<string, string> {
  return Object.fromEntries(lignes.map((ligne) => [ligne.denreeId, valeurDuChamp(formulaire, `ligne-${ligne.denreeId}`)]));
}

/** Refus local d'une saisie avant l'envoi : motif, puis quantités. */
function refus(motif: string | null, lignes: unknown): ErreurApi | null {
  if (motif === null) return new ErreurApi(400, INVALIDE, [{ champ: "motif", code: MOTIF_INVALIDE }]);
  return lignes === null ? new ErreurApi(400, INVALIDE, [{ champ: "lignes", code: QUANTITE_INVALIDE }]) : null;
}

/**
 * Avenant d'un bon envoyé (VF-92, CA-7, CA-8) : nouvelle quantité de chaque ligne (la quantité en vigueur à côté) et motif ; seules les
 * lignes changées sont envoyées, sur la version lue. Le serveur refuse un avenant sans changement ou qui vide la commande.
 */
export function ModaleAvenant({ commande, onFermer }: { readonly commande: Commande; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const idErreurLignes = useId();
  const avenant = useTransitionCommande(commande.id);
  const [refusLocal, setRefusLocal] = useState<ErreurApi | null>(null);
  const erreur = refusLocal ?? avenant.error;
  const lignesCommandees = commande.lignesCommandees;
  const etablir = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    const motif = motifCycle(valeurDuChamp(formulaire, "motif"));
    const lignes = lignesAvenant(lignesCommandees, saisies(formulaire, lignesCommandees));
    const local = refus(motif, lignes);
    setRefusLocal(local);
    if (motif === null || lignes === null) return;
    avenant.mutate({ nature: "avenant", saisie: { motif, lignes }, version: commande.version }, { onSuccess: onFermer });
  };
  const codeLignes = erreur instanceof ErreurApi ? erreur.erreurDuChamp("lignes") : undefined;
  return (
    <ModaleDialogue titre={t("approvisionnement.cycle.avenant.titre", { numero: commande.numero })} onFermer={onFermer}>
      <form onSubmit={etablir} noValidate>
        <p>{t("approvisionnement.cycle.avenant.explication")}</p>
        <fieldset>
          <legend>{t("approvisionnement.cycle.avenant.lignes")}</legend>
          {lignesCommandees.map((ligne) => <ChampLigne key={ligne.denreeId} ligne={ligne}
            erreur={codeLignes === undefined ? undefined : idErreurLignes} />)}
          {codeLignes !== undefined && <p id={idErreurLignes} className="erreur-champ">{t(`commun.erreur.${codeLignes}`)}</p>}
        </fieldset>
        <ChampFormulaire libelle={t("approvisionnement.cycle.avenant.motif")} nom="motif" erreur={erreur}
          aide={t("approvisionnement.cycle.aideMotif")} />
        {erreur !== null && !(erreur instanceof ErreurApi && (erreur.erreurDuChamp("motif") !== undefined || codeLignes !== undefined))
          && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" className="principal" disabled={avenant.isPending}>{t("approvisionnement.cycle.avenant.etablir")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
