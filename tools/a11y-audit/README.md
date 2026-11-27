# Audit d'accessibilité

Analyse automatique (axe-core, WCAG 2.1 AA) des 22 écrans de LearnHub, avec une API simulée : chaque écran est affiché dans un état rempli, sans backend. Résultats et corrections : [rapport d'utilisabilité](../../docs/rapport-utilisabilite.md).

Prérequis : Node.js, Python 3 et Playwright pour Python (`pip install playwright && playwright install chromium`).

```bash
# 1. Servir le frontend construit
cd frontend && npm run build && npx vite preview --port 4173

# 2. Dans un autre terminal
cd tools/a11y-audit && npm install
python audit.py 1280 light    # largeur, thème (light ou dark)
python audit.py 390 dark
```

Le script affiche, pour chaque écran, les règles non respectées et signale un défilement horizontal. Le détail est écrit dans `audit_<largeur>_<thème>.json`.
