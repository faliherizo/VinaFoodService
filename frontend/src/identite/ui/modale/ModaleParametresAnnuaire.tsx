import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirParametresAnnuaire, useRechargerParametresAnnuaire } from "../../application/cas-utilisation/useAnnuaire";
import type { ParametresAnnuaire, SaisieParametresAnnuaire } from "../../domaine/modele/Annuaire";
import { ChampTexteLong } from "../composant/ChampTexteLong";

interface Proprietes {
  readonly parametres: ParametresAnnuaire;
  readonly onFermer: () => void;
}

const CHAMPS = ["url", "baseRecherche", "attributIdentifiant", "baseGroupes", "compteService"] as const;

function saisieDu(donnees: FormData): SaisieParametresAnnuaire {
  const texte = (nom: string) => valeurDuChamp(donnees, nom).trim();
  return { estActif: donnees.get("estActif") === "on", url: texte("url"), baseRecherche: texte("baseRecherche"),
    attributIdentifiant: texte("attributIdentifiant"), baseGroupes: texte("baseGroupes"), compteService: texte("compteService"),
    certificatAutorite: texte("certificatAutorite") };
}

/**
 * Modification des paramètres de l'annuaire (VM-06) sur la version lue (ADR 0040) : une modification concurrente est nommée par
 * l'alerte commune et la version courante se recharge sans perdre la saisie. Aucun champ ne reçoit le secret du compte de service.
 */
export function ModaleParametresAnnuaire({ parametres, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const definition = useDefinirParametresAnnuaire();
  const rechargement = useRechargerParametresAnnuaire();
  const [version, setVersion] = useState(parametres.version);
  const [estRecharge, setEstRecharge] = useState(false);
  const conflit = definition.error instanceof ErreurApi ? definition.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setEstRecharge(false);
    definition.mutate({ saisie: saisieDu(new FormData(evenement.currentTarget)), version }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); setEstRecharge(true); definition.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("annuaire.parametres.modification")} onFermer={onFermer}>
      <p>{t("annuaire.parametres.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {definition.isError && conflit === null && <AlerteErreur erreur={definition.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      <div role="status">{estRecharge && <p>{t("commun.conflit.recharge")}</p>}</div>
      <form onSubmit={soumettre} noValidate>
        <label className="case">
          <input type="checkbox" name="estActif" defaultChecked={parametres.estActif} />
          {t("annuaire.parametres.activer")}
        </label>
        {CHAMPS.map((champ) => (
          <ChampFormulaire key={champ} libelle={t(`annuaire.champ.${champ}`)} nom={champ} erreur={definition.error}
            aide={t(`annuaire.aide.${champ}`)} valeurInitiale={parametres[champ]} />
        ))}
        <ChampTexteLong libelle={t("annuaire.champ.certificatAutorite")} nom="certificatAutorite" erreur={definition.error}
          aide={t("annuaire.aide.certificatAutorite")} valeurInitiale={parametres.certificatAutorite} />
        <p>{t("annuaire.parametres.secretAuCoffre")}</p>
        <button type="submit" disabled={definition.isPending}>{t("annuaire.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
