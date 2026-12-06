import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAjuster } from "../../application/cas-utilisation/useEcrituresInventaire";
import type { PositionDenree, ReferencesInventaire } from "../../domaine/modele/Inventaire";
import { enVigueur, libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly siteId: string;
  readonly positions: readonly PositionDenree[];
  readonly references: ReferencesInventaire;
  readonly onFermer: () => void;
}

const CHAMPS = ["denreeId", "quantite", "uniteId", "motifId", "commentaire"];

/** Commentaire facultatif (≤ 500) ; l'erreur du serveur est reliée au champ. */
function ChampCommentaire({ erreur }: { readonly erreur: unknown }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("commentaire") : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("inventaire.ajustement.commentaire")}</label>
      <textarea id={id} name="commentaire" rows={3} maxLength={500} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? undefined : `${id}-erreur`} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/** Denrée ajustée, choisie parmi celles de la page affichée ; son unité principale est proposée par défaut. */
function ChoixDenree({ positions, denreeId, onChoisir, erreur }: { readonly positions: readonly PositionDenree[]; readonly denreeId: string;
  readonly onChoisir: (id: string) => void; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("denreeId") : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("inventaire.ajustement.denree")}</label>
      <select id={id} value={denreeId} onChange={(evenement) => onChoisir(evenement.currentTarget.value)} aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
        {positions.map((position) => <option key={position.denreeId} value={position.denreeId}>{position.nom}</option>)}
      </select>
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/** « Ajuster avec un motif » : un ajustement est un mouvement motivé ajouté au journal, jamais une réécriture. */
export function ModaleAjustement({ siteId, positions, references, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const ajustement = useAjuster();
  const [denreeId, setDenreeId] = useState(positions[0]?.denreeId ?? "");
  const unitePrincipale = positions.find((position) => position.denreeId === denreeId)?.unitePrincipaleId ?? "";
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    ajustement.mutate({ siteId, saisie: { denreeId, quantite: valeurDuChamp(formulaire, "quantite"), uniteId: valeurDuChamp(formulaire, "uniteId"),
      motifId: valeurDuChamp(formulaire, "motifId"), commentaire: valeurDuChamp(formulaire, "commentaire") } }, { onSuccess: onFermer });
  };
  const erreur = ajustement.error;
  const erreurDeChamp = erreur instanceof ErreurApi && CHAMPS.some((champ) => erreur.erreurDuChamp(champ) !== undefined);
  return (
    <ModaleDialogue titre={t("inventaire.ajustement.titre")} onFermer={onFermer}>
      <p>{t("inventaire.ajustement.explication")}</p>
      <form onSubmit={enregistrer} noValidate>
        <ChoixDenree positions={positions} denreeId={denreeId} onChoisir={setDenreeId} erreur={erreur} />
        <ChampFormulaire libelle={t("inventaire.ajustement.quantite")} nom="quantite" aide={t("inventaire.ajustement.aideQuantite")} erreur={erreur} />
        <ChampSelection key={denreeId} libelle={t("inventaire.ajustement.unite")} nom="uniteId" erreur={erreur} valeurInitiale={unitePrincipale}
          options={references.unites.map((unite) => ({ valeur: unite.id, libelle: libelleReference(references.unites, unite.id, i18n.language) }))} />
        <ChampSelection libelle={t("inventaire.ajustement.motif")} nom="motifId" erreur={erreur} optionVide={t("inventaire.ajustement.choisirMotif")}
          options={enVigueur(references.motifs).map((motif) => ({ valeur: motif.id, libelle: libelleReference(references.motifs, motif.id, i18n.language) }))} />
        <ChampCommentaire erreur={erreur} />
        {erreur !== null && !erreurDeChamp && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" disabled={ajustement.isPending || denreeId === ""}>{t("inventaire.ajustement.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
