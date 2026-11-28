"""
Builds the printable user-test kit (docs/tests-utilisateurs/kit-tests-utilisateurs.pdf) and the
sample PDF lesson used in task F2 (docs/tests-utilisateurs/fichiers/commandes-git.pdf).

The content follows section 4 of docs/rapport-utilisabilite.md: keep both in sync.
Usage: python tools/user-test-kit/build_kit.py   (from the repository root; needs reportlab)
"""
from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import mm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (KeepTogether, PageBreak, Paragraph, SimpleDocTemplate, Spacer, Table,
                                TableStyle)

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "docs" / "tests-utilisateurs"

# DejaVu ships with most Linux distributions and covers French accents
FONT_DIR = Path("/usr/share/fonts/truetype/dejavu")
pdfmetrics.registerFont(TTFont("Sans", str(FONT_DIR / "DejaVuSans.ttf")))
pdfmetrics.registerFont(TTFont("Sans-Bold", str(FONT_DIR / "DejaVuSans-Bold.ttf")))
pdfmetrics.registerFont(TTFont("Mono", str(FONT_DIR / "DejaVuSansMono.ttf")))
pdfmetrics.registerFontFamily("Sans", normal="Sans", bold="Sans-Bold")

INK = colors.HexColor("#17322B")
GREEN = colors.HexColor("#1E6B52")
SAFFRON = colors.HexColor("#E8B23A")
LINE = colors.HexColor("#DCE3E0")
MUTED = colors.HexColor("#55645E")
PAPER = colors.HexColor("#F4F7F6")

H1 = ParagraphStyle("h1", fontName="Sans-Bold", fontSize=20, leading=25, textColor=INK, spaceAfter=4 * mm)
H2 = ParagraphStyle("h2", fontName="Sans-Bold", fontSize=13, leading=17, textColor=INK, spaceBefore=5 * mm, spaceAfter=2.5 * mm)
BODY = ParagraphStyle("body", fontName="Sans", fontSize=10, leading=14.5, textColor=colors.black, spaceAfter=2 * mm)
SMALL = ParagraphStyle("small", parent=BODY, fontSize=8.5, leading=11.5, textColor=MUTED)
CELL = ParagraphStyle("cell", parent=BODY, spaceAfter=0)
CELL_B = ParagraphStyle("cellb", parent=CELL, fontName="Sans-Bold")
BIG = ParagraphStyle("big", parent=BODY, fontSize=12.5, leading=18, spaceAfter=0)
CENTER = ParagraphStyle("center", parent=CELL, alignment=TA_CENTER)
KICKER = ParagraphStyle("kicker", parent=BODY, fontName="Sans-Bold", textColor=GREEN, fontSize=9, spaceAfter=1 * mm)

LEARNER_TASKS = [
    ("T1", "Créez-vous un compte apprenant.", "arrive sur son tableau de bord"),
    ("T2", "Trouvez un cours de développement web pour débutant et inscrivez-vous.", "inscrit, première leçon ouverte"),
    ("T3", "Suivez la première leçon, puis passez à la suivante.", "leçon marquée terminée, leçon suivante ouverte"),
    ("T4", "Passez le quiz du premier module.", "quiz envoyé, note lue"),
    ("T5", "Fermez l'onglet, revenez sur LearnHub et reprenez là où vous étiez.", "retrouve la leçon en moins d'une minute"),
    ("T6", "Terminez le cours et téléchargez votre certificat.", "PDF ouvert"),
    ("T7", "Montrez comment un employeur peut vérifier ce certificat.", "ouvre le lien de vérification ou scanne le QR code"),
]
TRAINER_TASKS = [
    ("F1", "Créez un cours « Initiation à Git » avec un module « Les bases ».", "cours et module créés"),
    ("F2", "Ajoutez une leçon vidéo et une leçon PDF avec les fichiers fournis.", "deux leçons avec leur fichier"),
    ("F3", "Mettez la leçon PDF avant la vidéo.", "ordre changé"),
    ("F4", "Ajoutez le quiz décrit ci-dessous, avec un seuil de réussite de 70 %.", "quiz enregistré, sans erreur restante"),
    ("F5", "Publiez le cours.", "statut « Publié »"),
    ("F6", "Dites-moi qui n'a pas terminé le cours et quelle question du quiz a été la plus ratée.",
     "répond juste (onglet Apprenants, résultats du quiz)"),
]
SUS = [
    "Je pense que j'aimerais utiliser LearnHub régulièrement.",
    "J'ai trouvé LearnHub inutilement complexe.",
    "J'ai trouvé LearnHub facile à utiliser.",
    "Je pense que j'aurais besoin de l'aide d'une personne technique pour utiliser LearnHub.",
    "J'ai trouvé que les différentes fonctions de LearnHub étaient bien intégrées.",
    "J'ai trouvé qu'il y avait trop d'incohérences dans LearnHub.",
    "J'imagine que la plupart des gens apprendraient très vite à utiliser LearnHub.",
    "J'ai trouvé LearnHub très lourd à utiliser.",
    "Je me suis senti(e) en confiance en utilisant LearnHub.",
    "J'ai dû apprendre beaucoup de choses avant de pouvoir utiliser LearnHub.",
]


def grid(rows, widths, header=True, zebra=False, pad=5):
    t = Table(rows, colWidths=widths, repeatRows=1 if header else 0)
    style = [
        ("GRID", (0, 0), (-1, -1), 0.6, LINE),
        ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
        ("TOPPADDING", (0, 0), (-1, -1), pad),
        ("BOTTOMPADDING", (0, 0), (-1, -1), pad),
        ("LEFTPADDING", (0, 0), (-1, -1), 6),
        ("RIGHTPADDING", (0, 0), (-1, -1), 6),
    ]
    if header:
        style += [("BACKGROUND", (0, 0), (-1, 0), PAPER)]
    if zebra:
        style += [("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, PAPER])]
    t.setStyle(TableStyle(style))
    return t


def p(text, style=CELL):
    return Paragraph(text, style)


def footer(canvas, doc, label="LearnHub – kit de tests utilisateurs"):
    canvas.saveState()
    canvas.setFont("Sans", 8)
    canvas.setFillColor(MUTED)
    canvas.drawString(18 * mm, 10 * mm, label)
    canvas.drawRightString(A4[0] - 18 * mm, 10 * mm, f"page {doc.page}")
    canvas.setFillColor(SAFFRON)
    canvas.rect(0, A4[1] - 4 * mm, A4[0], 4 * mm, stroke=0, fill=1)
    canvas.restoreState()


def participant_line():
    return grid([[p("Participant", CELL_B), "", p("Date", CELL_B), "", p("Animateur", CELL_B), ""]],
                [29 * mm, 34 * mm, 15 * mm, 28 * mm, 29 * mm, 39 * mm], header=False)


def kit():
    W = A4[0] - 36 * mm
    s = []

    # 1. Facilitator checklist
    s += [p("ANIMATEUR", KICKER), p("Préparer une séance de test", H1),
          p("Une séance dure 30 à 40 minutes. Ce kit suit le protocole décrit dans la section 4 du "
            "rapport d'utilisabilité (<font name='Mono'>docs/rapport-utilisabilite.md</font>) ; les résultats "
            "se reportent dans sa section 5.", BODY),
          p("Avant chaque participant", H2)]
    checks = [
        "Base remise à zéro : <font name='Mono'>docker compose down -v</font> puis <font name='Mono'>docker compose up -d</font>, attendre « healthy ».",
        "Navigateur en navigation privée, ouvert sur http://localhost:3000, fenêtre plein écran.",
        "Fichiers de la tâche F2 sur le bureau : <font name='Mono'>lecon-git-init.mp4</font> et <font name='Mono'>commandes-git.pdf</font> (dossier <font name='Mono'>docs/tests-utilisateurs/fichiers</font>).",
        "Pour F6 : un apprenant doit déjà avoir suivi le cours créé (le faire avec le compte apprenant@learnhub.local entre F5 et F6, ou enchaîner une séance apprenant).",
        "Imprimés : consentement, carte des tâches du profil, grille d'observation, questionnaire SUS.",
        "Chronomètre, et enregistrement d'écran seulement si le participant l'accepte.",
    ]
    s.append(grid([[p("☐", CENTER), p(c)] for c in checks], [10 * mm, W - 10 * mm], header=False))
    s += [p("Pendant la séance", H2)]
    for rule in [
        "Lire chaque tâche telle qu'elle est écrite, sans montrer où cliquer.",
        "Demander de penser à voix haute ; relancer par « Qu'est-ce que vous cherchez ? » plutôt que par une indication.",
        "Ne pas aider. Après 3 minutes de blocage, noter E (échec) et passer à la tâche suivante.",
        "Noter le temps, les hésitations, les clics hors du chemin attendu et les phrases marquantes, mot pour mot.",
    ]:
        s.append(p("• " + rule, BODY))
    s += [p("Comptes de démonstration", H2),
          grid([[p("Rôle", CELL_B), p("E-mail", CELL_B), p("Mot de passe", CELL_B)],
                ["Formateur", "formateur@learnhub.local", "Formateur123!"],
                ["Apprenant", "apprenant@learnhub.local", "Apprenant123!"],
                ["Administrateur", "admin@learnhub.local", "Admin123!"]],
               [35 * mm, 75 * mm, W - 110 * mm]),
          PageBreak()]

    # 2. Welcome script and consent
    s += [p("ANIMATEUR, À LIRE", KICKER), p("Accueil du participant", H1),
          p("« Merci de participer. Nous testons LearnHub, une plateforme de cours en ligne, <b>pas vous</b> : "
            "s'il y a une difficulté, c'est l'application qui doit être améliorée. Je vais vous lire des tâches "
            "une par une. Faites comme si vous étiez seul(e), et dites à voix haute ce que vous pensez, ce que "
            "vous cherchez, ce qui vous surprend. Je ne pourrai pas vous aider pendant les tâches, mais nous en "
            "parlerons à la fin. Vous pouvez arrêter à tout moment. »", BIG),
          Spacer(1, 8 * mm), p("PARTICIPANT", KICKER), p("Consentement", H1),
          p("J'accepte de participer à un test d'utilisabilité de la plateforme LearnHub, réalisé dans le cadre "
            "d'un projet académique. Je comprends que :", BODY)]
    for c in [
        "ma participation est volontaire et je peux l'arrêter à tout moment, sans avoir à me justifier ;",
        "l'animateur prend des notes sur mes actions et mes remarques ;",
        "les résultats sont anonymisés (je serai désigné(e) par un code, P1, P2…) et servent uniquement au rapport du projet ;",
        "aucune donnée personnelle saisie pendant le test n'est conservée après la séance (la base est remise à zéro).",
    ]:
        s.append(p("• " + c, BODY))
    s += [Spacer(1, 4 * mm),
          grid([[p("☐ J'accepte que mon écran soit enregistré pendant la séance.")],
                [p("☐ Je refuse l'enregistrement de l'écran (seules des notes seront prises).")]],
               [W], header=False),
          Spacer(1, 8 * mm),
          grid([[p("Nom et prénom", CELL_B), ""], [p("Date", CELL_B), ""], [p("Signature", CELL_B), ""]],
               [40 * mm, W - 40 * mm], header=False, pad=12),
          PageBreak()]

    # 3. Task cards
    def task_card(title, tasks, extra=None):
        out = [p("PARTICIPANT", KICKER), p(title, H1),
               p("Lisez la tâche, faites-la, puis prévenez l'animateur quand vous pensez avoir terminé.", BODY),
               Spacer(1, 2 * mm)]
        out.append(grid([[p(f"<b>{code}</b>", BIG), p(text, BIG)] for code, text, _ in tasks],
                        [16 * mm, W - 16 * mm], header=False, pad=10))
        if extra:
            out += extra
        out.append(PageBreak())
        return out

    s += task_card("Tâches – apprenant", LEARNER_TASKS)
    quiz = [
        Spacer(1, 4 * mm),
        p("Quiz de la tâche F4", H2),
        grid([[p("Question", CELL_B), p("Type", CELL_B), p("Réponses (les bonnes en gras)", CELL_B)],
              [p("Quelle commande crée un nouveau dépôt Git ?"), p("une seule réponse"),
               p("<b>git init</b> · git start · git new")],
              [p("Quelles commandes enregistrent une modification dans l'historique ?"), p("plusieurs réponses"),
               p("<b>git add</b> · <b>git commit</b> · git status")]],
             [W * 0.45, W * 0.2, W * 0.35]),
        p("Titre du quiz : « Quiz : les bases ». Seuil de réussite : 70 %.", SMALL),
    ]
    s += task_card("Tâches – formateur", TRAINER_TASKS, quiz)

    # 4. Observation grids
    def observation(title, tasks):
        rows = [[p("Tâche", CELL_B), p("Réussite attendue", CELL_B), p("R/D/E", CELL_B), p("Temps", CELL_B),
                 p("Hésitations, erreurs, citations", CELL_B)]]
        for code, _, success in tasks:
            rows.append([p(f"<b>{code}</b>"), p(success, SMALL), "", "", ""])
        return [p("ANIMATEUR", KICKER), p(title, H1), participant_line(), Spacer(1, 4 * mm),
                grid(rows, [17 * mm, 44 * mm, 19 * mm, 19 * mm, W - 99 * mm], pad=16),
                p("R = réussie sans aide · D = réussie avec difficulté (hésitation longue, détour) · "
                  "E = échouée ou abandonnée après 3 minutes.", SMALL),
                PageBreak()]

    s += observation("Grille d'observation – apprenant", LEARNER_TASKS)
    s += observation("Grille d'observation – formateur", TRAINER_TASKS)

    # 5. SUS
    rows = [["", p("Pas du tout d'accord", SMALL), "", "", p("Tout à fait d'accord", SMALL), ""],
            ["", p("1", CENTER), p("2", CENTER), p("3", CENTER), p("4", CENTER), p("5", CENTER)]]
    for i, q in enumerate(SUS, 1):
        rows.append([p(f"<b>{i}.</b> {q}")] + [p("☐", CENTER)] * 5)
    sus = Table(rows, colWidths=[W - 5 * 17 * mm] + [17 * mm] * 5)
    sus.setStyle(TableStyle([
        ("SPAN", (1, 0), (2, 0)), ("SPAN", (4, 0), (5, 0)),
        ("GRID", (0, 1), (-1, -1), 0.6, LINE),
        ("BACKGROUND", (0, 1), (-1, 1), PAPER),
        ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
        ("TOPPADDING", (0, 2), (-1, -1), 8), ("BOTTOMPADDING", (0, 2), (-1, -1), 8),
    ]))
    s += [p("PARTICIPANT", KICKER), p("Votre avis sur LearnHub", H1), participant_line(), Spacer(1, 3 * mm),
          p("Pour chaque phrase, cochez une case. Répondez spontanément, sans trop réfléchir.", BODY),
          sus, Spacer(1, 6 * mm),
          KeepTogether([
              p("Calcul (animateur)", H2),
              p("Questions impaires (1, 3, 5, 7, 9) : réponse − 1. Questions paires (2, 4, 6, 8, 10) : 5 − réponse. "
                "Additionner les dix valeurs, puis multiplier par 2,5. Score de 0 à 100 ; la moyenne habituelle "
                "est autour de 68.", SMALL),
              grid([[p("Somme impaires", CELL_B), "", p("Somme paires", CELL_B), "", p("Score SUS", CELL_B), ""]],
                   [32 * mm, 22 * mm, 30 * mm, 22 * mm, 26 * mm, W - 132 * mm], header=False, pad=10)]),
          PageBreak()]

    # 6. Debrief
    s += [p("ANIMATEUR", KICKER), p("Entretien final (5 minutes)", H1), participant_line(), Spacer(1, 3 * mm)]
    for q in [
        "Qu'est-ce qui vous a plu dans LearnHub ?",
        "À quel moment avez-vous hésité ou été gêné(e) ?",
        "Y a-t-il quelque chose que vous vous attendiez à trouver et qui manquait ?",
        "Si vous pouviez changer une seule chose, laquelle ?",
        "Utiliseriez-vous LearnHub pour suivre (ou donner) un cours ? Pourquoi ?",
    ]:
        s.append(KeepTogether([p(q, H2), grid([[""]], [W], header=False, pad=26)]))

    doc = SimpleDocTemplate(str(OUT / "kit-tests-utilisateurs.pdf"), pagesize=A4, leftMargin=18 * mm,
                            rightMargin=18 * mm, topMargin=16 * mm, bottomMargin=18 * mm,
                            title="LearnHub – kit de tests utilisateurs", author="LearnHub")
    doc.build(s, onFirstPage=footer, onLaterPages=footer)


def lesson_pdf():
    """Two-page Git cheat sheet: the document lesson uploaded in task F2."""
    W = A4[0] - 40 * mm
    code = ParagraphStyle("code", parent=BODY, fontName="Mono", fontSize=9.5, spaceAfter=0)
    s = [p("INITIATION À GIT – LEÇON 2", KICKER), p("Les commandes de base", H1),
         p("Git enregistre l'historique d'un projet sous forme de <i>commits</i> : des photos de l'état des "
           "fichiers à un moment donné, avec un message qui explique le changement.", BODY),
         p("Créer et inspecter un dépôt", H2)]
    for title, rows in [
        ("", [("git init", "crée un dépôt dans le dossier courant"),
              ("git status", "montre les fichiers modifiés, suivis ou non"),
              ("git log --oneline", "affiche l'historique, un commit par ligne")]),
        ("Enregistrer une modification", [("git add fichier.txt", "prépare le fichier pour le prochain commit"),
                                          ("git add .", "prépare tous les fichiers modifiés"),
                                          ("git commit -m \"message\"", "enregistre les fichiers préparés")]),
        ("Travailler avec des branches", [("git switch -c ma-branche", "crée une branche et s'y place"),
                                          ("git switch main", "revient sur la branche main"),
                                          ("git merge ma-branche", "intègre ma-branche dans la branche courante")]),
    ]:
        if title:
            s.append(p(title, H2))
        s.append(grid([[p(c, code), p(d, CELL)] for c, d in rows], [70 * mm, W - 70 * mm], header=False, zebra=True))
    s += [PageBreak(), p("Le cycle de travail", H1)]
    for i, step in enumerate([
        "Modifier des fichiers dans l'éditeur.",
        "Vérifier ce qui a changé avec <font name='Mono'>git status</font>.",
        "Préparer les fichiers avec <font name='Mono'>git add</font>.",
        "Enregistrer avec <font name='Mono'>git commit -m \"…\"</font>, en décrivant <i>pourquoi</i> le changement a été fait.",
        "Recommencer : de petits commits fréquents sont plus faciles à relire et à annuler.",
    ], 1):
        s.append(p(f"<b>{i}.</b> {step}", BIG))
    s += [Spacer(1, 6 * mm), p("À retenir", H2),
          p("Un bon message de commit est court, au présent, et dit ce que fait le changement : "
            "« Ajoute la page de connexion » plutôt que « modifs ».", BODY),
          Spacer(1, 10 * mm), p("Document d'exemple pour les tests utilisateurs de LearnHub.", SMALL)]
    doc = SimpleDocTemplate(str(OUT / "fichiers" / "commandes-git.pdf"), pagesize=A4, leftMargin=20 * mm,
                            rightMargin=20 * mm, topMargin=18 * mm, bottomMargin=18 * mm,
                            title="Initiation à Git – les commandes de base", author="LearnHub")
    lesson_footer = lambda canvas, d: footer(canvas, d, "Initiation à Git – document d'exemple LearnHub")
    doc.build(s, onFirstPage=lesson_footer, onLaterPages=lesson_footer)


if __name__ == "__main__":
    (OUT / "fichiers").mkdir(parents=True, exist_ok=True)
    kit()
    lesson_pdf()
    print("Kit écrit dans", OUT)
