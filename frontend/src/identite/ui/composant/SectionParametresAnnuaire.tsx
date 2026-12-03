import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useParametresAnnuaire } from "../../application/cas-utilisation/useAnnuaire";
import type { ParametresAnnuaire } from "../../domaine/modele/Annuaire";

interface Proprietes {
  /** Absent sans `identite.administrer` : la modification n'est pas proposée (le serveur la refuse de toute façon). */
  readonly onModifier?: ((parametres: ParametresAnnuaire) => void) | undefined;
}

const CHAMPS = ["url", "baseRecherche", "attributIdentifiant", "baseGroupes", "compteService"] as const;

/**
 * Paramètres de l'annuaire LDAPS (VM-06, CA-2, CA-3, CA-13), en lecture : le secret du compte de service n'est jamais affiché ni
 * saisi ici — l'état dit seulement si l'exploitation l'a déposé au coffre.
 */
export function SectionParametresAnnuaire({ onModifier }: Proprietes) {
  const { t } = useTranslation();
  const parametres = useParametresAnnuaire();
  const lus = parametres.data;
  const valeur = (texte: string) => (texte === "" ? t("annuaire.parametres.nonRenseigne") : texte);
  return (
    <section aria-labelledby="titre-parametres-annuaire">
      <h2 id="titre-parametres-annuaire">{t("annuaire.parametres.titre")}</h2>
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {lus !== undefined && (
        <>
          <dl>
            <dt>{t("annuaire.parametres.etat")}</dt>
            <dd>{t(lus.estActif ? "annuaire.parametres.actif" : "annuaire.parametres.inactif")}</dd>
            {CHAMPS.map((champ) => [<dt key={`${champ}-libelle`}>{t(`annuaire.champ.${champ}`)}</dt>,
              <dd key={`${champ}-valeur`}>{valeur(lus[champ])}</dd>])}
            <dt>{t("annuaire.champ.certificatAutorite")}</dt>
            <dd>{t(lus.certificatAutorite === "" ? "annuaire.parametres.certificatAbsent" : "annuaire.parametres.certificatFourni")}</dd>
            <dt>{t("annuaire.parametres.secret")}</dt>
            <dd>{t(lus.secretServiceConfigure ? "annuaire.parametres.secretConfigure" : "annuaire.parametres.secretNonConfigure")}</dd>
          </dl>
          {onModifier !== undefined && <button type="button" onClick={() => { onModifier(lus); }}>{t("annuaire.parametres.modifier")}</button>}
        </>
      )}
    </section>
  );
}
