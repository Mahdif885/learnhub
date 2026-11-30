# Accessibility audit: renders every screen with mocked API data, runs axe-core, flags horizontal scroll.
# Usage: python audit.py <width> <light|dark> [fr|en|ar]  (frontend served on http://localhost:4173)
import asyncio, json, re, sys
sys.path.insert(0, '.')
import mocks as M
from playwright.async_api import async_playwright
AXE = open('node_modules/axe-core/axe.min.js').read()

def user(role):
    return {"id": 1 if role == 'ADMIN' else 3, "email": "x@y", "firstName": {"APPRENANT": "Amira", "FORMATEUR": "Sami", "ADMIN": "Admin"}[role],
            "lastName": "Trabelsi", "role": role, "bio": None, "createdAt": "2026-10-01T00:00:00Z", "emailVerified": True}

def routes(role, det, verified=True):
    me = {**user(role), "emailVerified": verified}
    return [
        ('/api/auth/me', me), ('/api/auth/verify-email', {"token": "x", "expiresAt": "2026-12-01T00:00:00Z", "user": me, "verificationRequired": False}), ('/api/auth/forgot-password', {}), ('/admin/reviews', M.admin_reviews), ('/api/health', {"status": "UP"}),
        ('/api/public/stats', {"publishedCourses": 7, "learners": 12, "trainers": 3, "certificates": 4}),
        ('/api/me/live-classes', M.my_live_classes), ('/live-classes', M.live_classes_editor), ('/readiness', M.readiness), ('/trainer/courses/outline', M.outline),
        ('/api/me/notifications', M.notifs), ('/api/me/dashboard', M.learner), ('/api/me/certificates', M.certs),
        ('/api/me/enrollments', [M.enr(1, "Introduction à React", "introduction-a-react", 60.0)]),
        ('/api/trainer/dashboard', M.trainer), ('/api/admin/stats', M.admin), ('/api/admin/users', M.users),
        ('/reviews', {"average": 4.5, "count": 2, "distribution": [0, 0, 0, 1, 1], "mine": None, "canReview": True, "reason": None, "items": [{"id": 1, "authorName": "Amira T.", "rating": 5, "comment": "Très clair.", "createdAt": "2026-11-20T10:00:00Z", "updatedAt": "2026-11-20T10:00:00Z", "mine": False}]}),
        ('/funnel', M.funnel), ('/learners', M.learners), ('/api/categories', [{"id": 1, "name": "Développement Web", "slug": "developpement-web"}]),
        ('verify/LH-2026-7KQ2MX9A', M.ver),
        ('/quizzes/5/results', M.results), ('/api/quizzes/5', M.info), ('/api/attempts/41', M.running), ('/api/attempts/40', M.finished),
        ('/api/payments/config', M.pay_config), ('/api/payments/subscription', M.subscription), ('/api/payments/mine', M.purchases),
        ('/api/payments/confirm', M.paid), ('/api/payments/purchases/7', M.purchase),
        ('/public/trainers/', M.trainer_profile),
        ('/announcements', M.announcements_editor if role in ('FORMATEUR', 'ADMIN') else M.announcements),
        ('/tutor/status', M.tutor_status), ('/study-aid', M.study_aid), ('/exercise', M.exercise), ('/me/notes', M.notes), ('/note', M.note), ('/related', M.related), ('/quiz-drafts', M.quiz_drafts),
        ('/live/sessions/111111', M.live_host('LOBBY')), ('/live/sessions/222222', M.live_host('QUESTION')),
        ('/live/sessions/333333', M.live_host('REVEAL')), ('/live/sessions/444444', M.live_host('ENDED')),
        ('/live/play/555555', M.live_play('LOBBY')), ('/live/play/666666', M.live_play('QUESTION')),
        ('/live/play/777777', M.live_play('REVEAL')), ('/live/play/888888', M.live_play('LOBBY', joined=False)),
        ('/questions/inbox', M.qa_inbox), ('/questions', M.qa_list),
        ('/api/lessons/', M.lesson), ('/api/trainer/courses/', det), ('/api/courses/', det),
    ]

PAGES = [
    ('landing', None, '/'), ('login', None, '/login'), ('register', None, '/register'),
    ('verify', None, '/certificates/verify/LH-2026-7KQ2MX9A'),
    ('forgot-password', None, '/forgot-password'), ('reset-password', None, '/reset-password?token=abc'),
    ('verify-email', None, '/verify-email?token=abc'), ('check-email', None, '/check-email'),
    ('profile', 'APPRENANT', '/profile'), ('profile-unverified', 'APPRENANT', '/profile?unverified'),
    ('profile-trainer', 'FORMATEUR', '/profile'),
    ('learner-dashboard', 'APPRENANT', '/'), ('catalog', 'APPRENANT', '/catalog'),
    ('course-detail', 'APPRENANT', '/catalog/introduction-a-react'),
    ('lesson', 'APPRENANT', '/learn/introduction-a-react/103'),
    ('lesson-qa-open', 'APPRENANT', '/learn/introduction-a-react/103#question-31'),
    ('lesson-notes', 'APPRENANT', '/learn/introduction-a-react/103#notes'),
    ('lesson-review', 'APPRENANT', '/learn/introduction-a-react/103#revision'),
    ('quiz-intro', 'APPRENANT', '/learn/introduction-a-react/quiz/5'),
    ('quiz-run', 'APPRENANT', '/learn/introduction-a-react/quiz/5?attempt=41'),
    ('quiz-result', 'APPRENANT', '/learn/introduction-a-react/quiz/5?attempt=40'),
    ('checkout', 'APPRENANT', '/checkout/simulated/7'), ('payment-return', 'APPRENANT', '/payment/return?purchase=7'),
    ('premium', 'APPRENANT', '/premium'), ('purchases', 'APPRENANT', '/purchases'), ('premium-guest', None, '/premium'),
    ('trainer-profile', None, '/trainers/2'), ('catalog-sorted', 'APPRENANT', '/catalog?sort=rating&price=free'),
    ('course-enrolled', 'APPRENANT', '/catalog/introduction-a-react?enrolled'),
    ('course-announcements', 'FORMATEUR', '/studio/courses/1?tab=announcements'),
    ('admin-reviews', 'ADMIN', '/admin?tab=reviews'),
    ('my-courses', 'APPRENANT', '/my-courses'), ('certificates', 'APPRENANT', '/certificates'),
    ('trainer-dashboard', 'FORMATEUR', '/'), ('studio', 'FORMATEUR', '/studio'),
    ('course-editor', 'FORMATEUR', '/studio/courses/1'), ('course-learners', 'FORMATEUR', '/studio/courses/1?tab=learners'), ('course-stats', 'FORMATEUR', '/studio/courses/1?tab=stats'),
    ('course-info', 'FORMATEUR', '/studio/courses/1?tab=info'),
    ('course-editor-draft', 'FORMATEUR', '/studio/courses/1?draft'), ('course-classes', 'FORMATEUR', '/studio/courses/1?tab=classes'),
    ('ai-course', 'FORMATEUR', '/studio/new-with-ai'), ('ai-course-outline', 'FORMATEUR', '/studio/new-with-ai'),
    ('quiz-editor', 'FORMATEUR', '/studio/quizzes/new?module=10&course=1'),
    ('quiz-results', 'FORMATEUR', '/studio/quizzes/5/results'),
    ('questions-inbox', 'FORMATEUR', '/studio/questions'),
    ('live-host-lobby', 'FORMATEUR', '/studio/live/111111'), ('live-host-question', 'FORMATEUR', '/studio/live/222222'),
    ('live-host-reveal', 'FORMATEUR', '/studio/live/333333'), ('live-host-ended', 'FORMATEUR', '/studio/live/444444'),
    ('live-join', None, '/live'), ('live-nickname', None, '/live/888888'), ('live-lobby', None, '/live/555555'),
    ('live-question', None, '/live/666666'), ('live-reveal', None, '/live/777777'),
    ('admin-dashboard', 'ADMIN', '/'), ('admin-users', 'ADMIN', '/admin'), ('admin-categories', 'ADMIN', '/admin?tab=categories'),
]

async def run(width):
    out = {}
    async with async_playwright() as p:
        b = await p.chromium.launch()
        for name, role, path in PAGES:
            det = M.detail(enrolled=role == 'APPRENANT' and ('learn' in path or 'enrolled' in path), canEdit=role in ('FORMATEUR', 'ADMIN'), status='DRAFT' if 'draft' in path else 'PUBLISHED')
            pg = await b.new_page(viewport={'width': width, 'height': 900}, color_scheme=MODE)
            table = routes(role or 'APPRENANT', det, verified='unverified' not in path)
            def make(table):
              async def handler(route):
                  u = route.request.url
                  if re.search(r'/api/courses(\?|$)', u):
                      return await route.fulfill(json={"content": M.courses, "page": 0, "size": 12, "totalElements": 4, "totalPages": 1})
                  if '/api/trainer/courses' in u and not re.search(r'/api/trainer/courses/', u):
                      return await route.fulfill(json=[M.summ(1, "Introduction à React", "introduction-a-react")])
                  for k, v in table:
                      if k in u: return await route.fulfill(json=v)
                  return await route.fulfill(status=404, json={"message": "x"})
              return handler
            await pg.route('**/api/**', make(table))
            await pg.goto('http://localhost:4173/login')
            await pg.evaluate(f"localStorage.setItem('learnhub-lang', '{LANG}')")
            if role:
                await pg.evaluate("localStorage.setItem('learnhub.token','x')")
            await pg.goto('http://localhost:4173' + path); await pg.wait_for_timeout(1500)
            if name == 'ai-course-outline':  # the plan to review comes after asking for it
                await pg.fill('[data-testid=ai-course-topic]', 'Les bases de SQL'); await pg.click('[data-testid=ai-course-generate]'); await pg.wait_for_timeout(800)
            await pg.evaluate(AXE + "; void 0")
            res = await pg.evaluate("""async () => { const r = await axe.run(document, {runOnly: ['wcag2a','wcag2aa','wcag21a','wcag21aa','best-practice']});
                return r.violations.map(v => ({id: v.id, impact: v.impact, help: v.help, nodes: v.nodes.slice(0,4).map(n => n.target.join(' ') + ' :: ' + (n.failureSummary||'').split('\\n').slice(1,3).join(' '))})) }""")
            overflow = await pg.evaluate("document.documentElement.scrollWidth > window.innerWidth")
            out[name] = {"violations": res, "hscroll": overflow}
            if width < 500: await pg.screenshot(path=f'audit_{name}_m.png', full_page=True)
            await pg.close()
        await b.close()
    return out

if __name__ == '__main__':
    w = int(sys.argv[1]) if len(sys.argv) > 1 else 1280
    MODE = sys.argv[2] if len(sys.argv) > 2 else 'light'
    LANG = sys.argv[3] if len(sys.argv) > 3 else 'fr'  # fr, en or ar (right to left)
    r = asyncio.run(run(w))
    json.dump(r, open(f'audit_{w}_{MODE}_{LANG}.json', 'w'), ensure_ascii=False, indent=1)
    for k, v in r.items():
        print(k, 'HSCROLL' if v['hscroll'] else '', [(x['id'], x['impact'], len(x['nodes'])) for x in v['violations']])
