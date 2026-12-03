import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierValeur } from "../../application/cas-utilisation/useModifierValeur";
import type { Catalogue, ValeurCatalogue } from "../../domaine/modele/Catalogue";
import { libelleSaisi } from "../../domaine/regle/libelleSaisi";

interface Proprietes {
  readonly catalogue: Catalogue;
  readonly valeur: ValeurCatalogue;
  readonly onFermer: () => void;
}

/** Modification des libellés et de l'ordre d'une valeur (MT-04, règle 4 ; MT-04 bis, CA-7) : son code ne change pas. */
export function ModaleModificationValeur({ catalogue, valeur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const modification = useModifierValeur(catalogue.id, valeur.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    modification.mutate({
      libelles: { francais: valeurDuChamp(donnees, "libelles"), anglais: valeurDuChamp(donnees, "libelleAnglais") },
      ordre: valeurDuChamp(donnees, "ordre"),
    }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("referentiel.valeurs.modification.titre", { code: valeur.code })} onFermer={onFermer}>
      <p>{t("referentiel.valeurs.modification.explication", { code: valeur.code })}</p>
      {modification.isError && <AlerteErreur erreur={modification.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("referentiel.champ.libelleFrancais")} nom="libelles" erreur={modification.error}
          valeurInitiale={libelleSaisi(valeur.libelles, "fr-CA")} />
        <ChampFormulaire libelle={t("referentiel.champ.libelleAnglais")} nom="libelleAnglais" erreur={modification.error}
          valeurInitiale={libelleSaisi(valeur.libelles, "en-CA")} />
        <ChampFormulaire libelle={t("referentiel.valeurs.ordre")} aide={t("referentiel.valeurs.aideOrdre")} nom="ordre"
          erreur={modification.error} valeurInitiale={String(valeur.ordre)} />
        <button type="submit" disabled={modification.isPending}>{t("referentiel.valeurs.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
