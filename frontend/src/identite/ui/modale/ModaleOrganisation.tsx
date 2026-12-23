import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useChoisirOrganisation, useMettreFinAuRattachement } from "../../application/cas-utilisation/useCommandesAcces";
import { useOrganisationsRattachables, useOrganisationUtilisateur } from "../../application/cas-utilisation/useLecturesAcces";
import type {
  CibleRattachement, OrganisationRattachable, PeriodeRattachement, RattachementUtilisateur, Utilisateur,
} from "../../domaine/modele/Acces";

interface Proprietes {
  readonly utilisateur: Utilisateur;
  readonly onFermer: () => void;
}

/** Valeur de l'option « donneur d'ordre » : choix explicite, distinct de l'option vide (ADR 0201). */
const DONNEUR_ORDRE = "donneur-ordre";
const CHAMP = "rattachement";
/** Aucun choix fait : même refus que l'API, sans aller-retour. */
const CHOIX_REQUIS = new ErreurApi(400, "commun.validation", [{ champ: CHAMP, code: "identite.appartenance.rattachement-invalide" }]);

/** Libellé d'une cible : le donneur d'ordre, une organisation partenaire avec sa nature traduite, ou une organisation disparue. */
function useLibelleCible(organisations: readonly OrganisationRattachable[]): (cible: CibleRattachement) => string {
  const { t } = useTranslation();
  return (cible) => {
    if (cible.nature === "DONNEUR_ORDRE") return t("identite.organisation.donneurOrdre");
    const trouvee = organisations.find((organisation) => organisation.id === cible.partenaireId);
    return trouvee === undefined ? t("identite.organisation.inconnue") : t("identite.organisation.option", { code: trouvee.code,
      nom: trouvee.nom, nature: t(`identite.organisation.nature.${trouvee.nature}`) });
  };
}

function valeurDeLaCible(cible: CibleRattachement): string {
  return cible.nature === "DONNEUR_ORDRE" ? DONNEUR_ORDRE : cible.partenaireId;
}

function cibleDeLaValeur(valeur: string): CibleRattachement {
  return valeur === DONNEUR_ORDRE ? { nature: "DONNEUR_ORDRE" } : { nature: "ORGANISATION_PARTENAIRE", partenaireId: valeur };
}

/** Rattachement en vigueur et son début, ou l'absence de rattachement, qui retire tout accès. */
function RattachementActuel({ rattachement, libelle }: { readonly rattachement: RattachementUtilisateur;
  readonly libelle: (cible: CibleRattachement) => string; }) {
  const { t, i18n } = useTranslation();
  const enVigueur = rattachement.enVigueur;
  if (enVigueur === null) return <p>{t("identite.organisation.aucun")}</p>;
  return <p>{t("identite.organisation.actuelle", { organisation: libelle(enVigueur.cible),
    debut: formaterDateCivile(enVigueur.debut, i18n.language) })}</p>;
}

/** Périodes datées par le serveur, la plus récente d'abord. */
function Historique({ periodes, libelle }: { readonly periodes: readonly PeriodeRattachement[];
  readonly libelle: (cible: CibleRattachement) => string; }) {
  const { t, i18n } = useTranslation();
  const id = useId();
  if (periodes.length === 0) return null;
  return (
    <section aria-labelledby={id}>
      <h3 id={id}>{t("identite.organisation.historique")}</h3>
      <ul>
        {periodes.map((periode) => (
          <li key={`${periode.debut}-${valeurDeLaCible(periode.cible)}`}>
            {periode.fin === null
              ? t("identite.organisation.periodeEnCours", { organisation: libelle(periode.cible),
                debut: formaterDateCivile(periode.debut, i18n.language) })
              : t("identite.organisation.periodeTerminee", { organisation: libelle(periode.cible),
                debut: formaterDateCivile(periode.debut, i18n.language), fin: formaterDateCivile(periode.fin, i18n.language) })}
          </li>
        ))}
      </ul>
    </section>
  );
}

interface ProprietesRattachement {
  readonly utilisateur: string;
  readonly rattachement: RattachementUtilisateur;
  readonly organisations: readonly OrganisationRattachable[];
  readonly libelle: (cible: CibleRattachement) => string;
  readonly onFermer: () => void;
}

/** Choix explicite du rattachement : sans choix, refus sur le champ, comme l'API (ADR 0201). */
function FormulaireRattachement({ utilisateur, rattachement, organisations, libelle, onFermer }: ProprietesRattachement) {
  const { t } = useTranslation();
  const choix = useChoisirOrganisation(utilisateur);
  const [choixRequis, setChoixRequis] = useState(false);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const choisie = valeurDuChamp(new FormData(evenement.currentTarget), CHAMP);
    setChoixRequis(choisie === "");
    if (choisie !== "") choix.mutate(cibleDeLaValeur(choisie), { onSuccess: onFermer });
  };
  const enVigueur = rattachement.enVigueur;
  return (
    <>
      {choix.isError && <AlerteErreur erreur={choix.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("identite.organisation.champ")} nom={CHAMP} erreur={choixRequis ? CHOIX_REQUIS : choix.error}
          {...(enVigueur === null ? { optionVide: t("identite.organisation.choisir") } : {})}
          valeurInitiale={enVigueur === null ? "" : valeurDeLaCible(enVigueur.cible)} aide={t("identite.organisation.aide")}
          options={[{ valeur: DONNEUR_ORDRE, libelle: t("identite.organisation.donneurOrdre") },
            ...organisations.map((organisation) => ({ valeur: organisation.id,
              libelle: libelle({ nature: "ORGANISATION_PARTENAIRE", partenaireId: organisation.id }) }))]} />
        <button type="submit" disabled={choix.isPending}>{t("identite.organisation.enregistrer")}</button>
      </form>
    </>
  );
}

/** Fin du rattachement en vigueur : l'utilisateur n'a plus aucun accès dès sa requête suivante. */
function FinDuRattachement({ utilisateur, onFermer }: { readonly utilisateur: string; readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const fin = useMettreFinAuRattachement(utilisateur);
  return (
    <>
      {fin.isError && <AlerteErreur erreur={fin.error} />}
      <p>
        <button type="button" disabled={fin.isPending} onClick={() => { fin.mutate(undefined, { onSuccess: onFermer }); }}>
          {t("identite.organisation.mettreFin")}
        </button>
      </p>
    </>
  );
}

/**
 * Rattachement d'un utilisateur au donneur d'ordre ou à une organisation partenaire, daté par le serveur, et fin du rattachement
 * (VF-01c, VF-85, ADR 0101 et 0201) : sans rattachement en vigueur, l'utilisateur n'a aucun accès.
 */
export function ModaleOrganisation({ utilisateur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const actuel = useOrganisationUtilisateur(utilisateur.id);
  const organisations = useOrganisationsRattachables();
  const libelle = useLibelleCible(organisations.data ?? []);
  const erreurLecture = actuel.error ?? organisations.error;
  return (
    <ModaleDialogue titre={t("identite.organisation.titre", { nom: utilisateur.nomAffiche })} onFermer={onFermer}>
      <p>{t("identite.organisation.explication")}</p>
      {erreurLecture !== null && <AlerteErreur erreur={erreurLecture} />}
      {(actuel.isPending || organisations.isPending) && erreurLecture === null && <p role="status">{t("commun.chargement")}</p>}
      {actuel.isSuccess && organisations.isSuccess && (
        <>
          <RattachementActuel rattachement={actuel.data} libelle={libelle} />
          <FormulaireRattachement utilisateur={utilisateur.id} rattachement={actuel.data} organisations={organisations.data}
            libelle={libelle} onFermer={onFermer} />
          {actuel.data.enVigueur !== null && <FinDuRattachement utilisateur={utilisateur.id} onFermer={onFermer} />}
          <Historique periodes={actuel.data.periodes} libelle={libelle} />
        </>
      )}
    </ModaleDialogue>
  );
}
