import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useInscrireLot } from "../../application/cas-utilisation/useEcrituresInventaire";
import { useReferencesCongelation } from "../../application/cas-utilisation/useInventaire";
import type { PositionDenree, ReferencesInventaire } from "../../domaine/modele/Inventaire";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly siteId: string;
  readonly positions: readonly PositionDenree[];
  readonly references: ReferencesInventaire;
  readonly onFermer: () => void;
}

const CHAMPS = ["denreeId", "quantite", "uniteId", "peremption", "numeroLot", "lieuId"];

/** Erreur que le formulaire montre sous un champ ; les autres s'affichent en alerte. */
function estErreurDeChamp(erreur: Error | null): boolean {
  return erreur instanceof ErreurApi && CHAMPS.some((champ) => erreur.erreurDuChamp(champ) !== undefined);
}

function unitePrincipale(positions: readonly PositionDenree[], denreeId: string): string {
  return positions.find((position) => position.denreeId === denreeId)?.unitePrincipaleId ?? "";
}

/** Denrée inscrite en lot, parmi celles de la page affichée ; l'erreur du serveur est reliée au champ. */
function ChoixDenree({ positions, denreeId, onChoisir, erreur }: { readonly positions: readonly PositionDenree[]; readonly denreeId: string;
  readonly onChoisir: (id: string) => void; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("denreeId") : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("inventaire.lot.denree")}</label>
      <select id={id} value={denreeId} onChange={(evenement) => onChoisir(evenement.currentTarget.value)} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
        {positions.map((position) => <option key={position.denreeId} value={position.denreeId}>{position.nom}</option>)}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/**
 * « Inscrire un lot » (VF-12, EF-34) : une partie du stock déjà présent hors lot reçoit sa péremption, son numéro et son lieu.
 * Les livraisons reçues créent leurs lots d'elles-mêmes ; aucun mouvement n'est ajouté au journal.
 */
export function ModaleLot({ siteId, positions, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const inscription = useInscrireLot();
  const lieux = useReferencesCongelation(siteId).data?.lieux ?? [];
  const [denreeId, setDenreeId] = useState(positions[0]?.denreeId ?? "");
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    inscription.mutate({ siteId, saisie: { denreeId, quantite: valeurDuChamp(formulaire, "quantite"), uniteId: valeurDuChamp(formulaire, "uniteId"),
      peremption: valeurDuChamp(formulaire, "peremption"), numero: valeurDuChamp(formulaire, "numeroLot"),
      lieuId: valeurDuChamp(formulaire, "lieuId") } }, { onSuccess: onFermer });
  };
  const erreur = inscription.error;
  return (
    <ModaleDialogue titre={t("inventaire.lot.titre")} onFermer={onFermer}>
      <p>{t("inventaire.lot.explication")}</p>
      <form onSubmit={enregistrer} noValidate>
        <ChoixDenree positions={positions} denreeId={denreeId} onChoisir={setDenreeId} erreur={erreur} />
        <ChampFormulaire libelle={t("inventaire.lot.quantite")} nom="quantite" aide={t("inventaire.lot.aideQuantite")} erreur={erreur} />
        <ChampSelection key={denreeId} libelle={t("inventaire.lot.unite")} nom="uniteId" erreur={erreur} valeurInitiale={unitePrincipale(positions, denreeId)}
          options={references.unites.map((unite) => ({ valeur: unite.id, libelle: libelleReference(references.unites, unite.id, i18n.language) }))} />
        <ChampFormulaire libelle={t("inventaire.lot.peremption")} nom="peremption" type="date" erreur={erreur} />
        <ChampFormulaire libelle={t("inventaire.lot.numero")} nom="numeroLot" aide={t("inventaire.lot.aideNumero")} erreur={erreur} />
        <ChampSelection libelle={t("inventaire.lot.lieu")} nom="lieuId" erreur={erreur} optionVide={t("inventaire.lot.sansLieu")}
          options={lieux.map((lieu) => ({ valeur: lieu.id, libelle: `${lieu.code} — ${lieu.nom}` }))} />
        {erreur !== null && !estErreurDeChamp(erreur) && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" disabled={inscription.isPending || denreeId === ""}>{t("inventaire.lot.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
