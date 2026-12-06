import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRetirerCongelation } from "../../application/cas-utilisation/useEcrituresInventaire";
import type { Congelation } from "../../domaine/modele/Inventaire";
import { formaterQuantite } from "../../domaine/regle/quantites";

interface Proprietes {
  readonly siteId: string;
  readonly congelation: Congelation;
  readonly onFermer: () => void;
}

/** Sortie du congélateur de portions d'un surplus (EF-44) : un retrait ajouté au registre, jamais une modification. */
export function ModaleRetrait({ siteId, congelation, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const retrait = useRetirerCongelation();
  const retirer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    retrait.mutate({ siteId, congelationId: congelation.id, quantite: valeurDuChamp(new FormData(evenement.currentTarget), "quantite") },
      { onSuccess: onFermer });
  };
  const erreur = retrait.error;
  const erreurDeChamp = erreur instanceof ErreurApi && erreur.erreurDuChamp("quantite") !== undefined;
  return (
    <ModaleDialogue titre={t("inventaire.retrait.titre", { produit: congelation.produit.nom })} onFermer={onFermer}>
      <p>{t("inventaire.retrait.explication", { portions: formaterQuantite(congelation.restante, i18n.language) })}</p>
      <form onSubmit={retirer} noValidate>
        <ChampFormulaire libelle={t("inventaire.retrait.portions")} nom="quantite" erreur={erreur}
          valeurInitiale={formaterQuantite(congelation.restante, i18n.language)} />
        {erreur !== null && !erreurDeChamp && <AlerteErreur erreur={erreur} />}
        <div className="actions">
          <button type="submit" disabled={retrait.isPending}>{t("inventaire.retrait.enregistrer")}</button>
        </div>
      </form>
    </ModaleDialogue>
  );
}
