package com.learnhub.mail;

import org.springframework.web.util.HtmlUtils;

/** The platform's e-mails (account, course announcements), in French, with a plain-text and an HTML version. */
public final class AccountEmails {

    private static final String GREEN = "#1E6B52";
    private static final String INK = "#17322B";

    private AccountEmails() {
    }

    public static Email verification(String to, String firstName, String link) {
        return build(to, "Confirmez votre adresse e-mail",
                "Bonjour " + firstName + ",",
                "Bienvenue sur LearnHub ! Confirmez votre adresse e-mail pour sécuriser votre compte "
                        + "et pouvoir récupérer votre mot de passe si vous l'oubliez.",
                "Confirmer mon adresse", link,
                "Ce lien est valable 24 heures. Si vous n'avez pas créé de compte, ignorez cet e-mail.");
    }

    /** Sign-up confirmation: the account does not exist until the link is clicked. */
    public static Email signUp(String to, String firstName, String link) {
        return build(to, "Confirmez votre adresse e-mail",
                "Bonjour " + firstName + ",",
                "Bienvenue sur LearnHub ! Cliquez sur le bouton ci-dessous pour confirmer votre adresse : "
                        + "votre compte sera créé et vous serez connecté.",
                "Confirmer et créer mon compte", link,
                "Ce lien est valable 24 heures. Si vous n'avez pas demandé à créer de compte, ignorez cet e-mail : "
                        + "aucun compte ne sera créé.");
    }

    public static Email passwordReset(String to, String firstName, String link) {
        return build(to, "Réinitialisez votre mot de passe",
                "Bonjour " + firstName + ",",
                "Vous avez demandé à réinitialiser le mot de passe de votre compte LearnHub.",
                "Choisir un nouveau mot de passe", link,
                "Ce lien est valable 1 heure et ne sert qu'une fois. Si vous n'êtes pas à l'origine de cette demande, "
                        + "ignorez cet e-mail : votre mot de passe actuel reste valable.");
    }

    public static Email passwordChanged(String to, String firstName, String loginLink) {
        return build(to, "Votre mot de passe a été modifié",
                "Bonjour " + firstName + ",",
                "Le mot de passe de votre compte LearnHub vient d'être modifié. Vos autres sessions ont été déconnectées.",
                "Se connecter", loginLink,
                "Si vous n'êtes pas à l'origine de ce changement, utilisez « Mot de passe oublié » sur la page de "
                        + "connexion pour reprendre la main sur votre compte.");
    }

    public static Email announcement(String to, String firstName, String courseTitle, String title, String body, String link) {
        return build(to, "[" + courseTitle + "] " + title,
                "Bonjour " + firstName + ",",
                "Votre formateur a publié une annonce dans « " + courseTitle + " » :\n\n" + title + "\n\n" + body,
                "Ouvrir le cours", link,
                "Vous recevez cet e-mail parce que vous suivez ce cours sur LearnHub.");
    }

    private static Email build(String to, String subject, String greeting, String body, String action, String link,
                               String footnote) {
        String text = greeting + "\n\n" + body + "\n\n" + action + " : " + link + "\n\n" + footnote + "\n\n— L'équipe LearnHub";
        String html = """
                <!doctype html>
                <html lang="fr"><body style="margin:0;background:#F3F6F4;font-family:Arial,Helvetica,sans-serif;color:%s">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"><tr><td align="center" style="padding:32px 16px">
                <table role="presentation" width="560" cellpadding="0" cellspacing="0" style="max-width:560px;background:#FFFFFF;border-radius:12px;border:1px solid #DCE5E0">
                <tr><td style="padding:28px 32px 8px;font-size:20px;font-weight:bold;color:%s">LearnHub</td></tr>
                <tr><td style="padding:8px 32px;font-size:16px;line-height:1.6">
                <p style="margin:0 0 12px">%s</p>
                <p style="margin:0 0 24px">%s</p>
                <p style="margin:0 0 24px"><a href="%s" style="display:inline-block;background:%s;color:#FFFFFF;text-decoration:none;font-weight:bold;padding:12px 20px;border-radius:8px">%s</a></p>
                <p style="margin:0 0 8px;font-size:13px;color:#55665F">Le bouton ne fonctionne pas ? Copiez ce lien dans votre navigateur :<br><span style="word-break:break-all">%s</span></p>
                <p style="margin:16px 0 0;font-size:13px;color:#55665F">%s</p>
                </td></tr>
                <tr><td style="padding:20px 32px 28px;font-size:13px;color:#55665F">— L'équipe LearnHub</td></tr>
                </table></td></tr></table></body></html>
                """.formatted(INK, GREEN, esc(greeting), esc(body), esc(link), GREEN, esc(action), esc(link), esc(footnote));
        return new Email(to, subject, text, html);
    }

    private static String esc(String value) {
        return HtmlUtils.htmlEscape(value, "UTF-8").replace("\n", "<br>");
    }
}
