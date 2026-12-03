package ca.vinaitsolution.vinafoodservice.notification.domaine.valeur;

/** Permission du module des notifications (ADR 0007) : désigner les destinataires, consulter la boîte d'envoi. */
public enum PermissionNotification {
    ADMINISTRER("notification.administrer");

    private final String code;

    PermissionNotification(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
