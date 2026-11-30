# Realistic API responses used by audit.py, so that each screen is shown filled in.
import re, datetime
T={"id":2,"firstName":"Sami","lastName":"Ben Ali","bio":"Développeur front-end depuis dix ans, formateur à l'ESPRIT."}
def summ(i,title,slug,status="PUBLISHED",cat=("Développement Web","developpement-web"),lessons=5,secs=3600,enr=12,thumb=None):
    return {"id":i,"title":title,"slug":slug,"shortDescription":"Les bases de React : composants, props, état et hooks, avec des exercices pratiques.","level":"BEGINNER","status":status,"language":"fr","estimatedDurationMinutes":90,"category":{"id":1,"name":cat[0],"slug":cat[1]},"trainer":T,"thumbnailUrl":thumb,"moduleCount":2,"lessonCount":lessons,"totalDurationSeconds":secs,"enrollmentCount":enr,"publishedAt":"2026-10-20T10:00:00Z","updatedAt":"2026-10-28T10:00:00Z","ratingAverage":4.5,"ratingCount":4}
courses=[summ(1,"Introduction à React","introduction-a-react"),summ(2,"Spring Boot et JAX-RS","spring-boot-jax-rs",cat=("Développement Web","developpement-web"),lessons=8,secs=7200),summ(3,"Analyse de données avec Python","python-data",cat=("Data & IA","data-ia"),lessons=12,secs=12600),summ(4,"Design d'interfaces accessibles","design-accessible",cat=("Design","design"),lessons=6,secs=2700)]
modules=[{"id":10,"title":"Les fondamentaux","description":"Composants, JSX et props","position":0,"lessons":[
 {"id":100,"title":"Qu'est-ce que React ?","type":"TEXT","position":0,"durationSeconds":300,"preview":True,"hasMedia":False},
 {"id":101,"title":"JSX et composants","type":"VIDEO","position":1,"durationSeconds":754,"preview":False,"hasMedia":True},
 {"id":102,"title":"Les props","type":"DOCUMENT","position":2,"durationSeconds":600,"preview":False,"hasMedia":True}],
 "quizzes":[{"id":5,"title":"Quiz : les fondamentaux","questionCount":3,"passingScore":70}]},
 {"id":11,"title":"État et hooks","description":None,"position":1,"lessons":[
 {"id":103,"title":"useState","type":"TEXT","position":0,"durationSeconds":900,"preview":False,"hasMedia":False},
 {"id":104,"title":"useEffect","type":"TEXT","position":1,"durationSeconds":900,"preview":False,"hasMedia":False}],"quizzes":[]}]
def detail(enrolled=False,canEdit=False,status="PUBLISHED"):
    return {"summary":summ(1,"Introduction à React","introduction-a-react",status=status),"description":"Une formation pratique pour construire vos premières interfaces avec React.\n\nPrérequis : bases de JavaScript.","thumbnailId":None,"modules":modules,"enrolled":enrolled,"canEdit":canEdit,"progress":None,"objectives":["Créer des composants React","Gérer l'état avec useState"],"skills":["React","JavaScript"],"trainerStats":{"courses":2,"learners":24}}
lesson={"id":103,"title":"useState","type":"TEXT","content":"useState ajoute une variable d'état locale à un composant fonctionnel.\n\nAppelez-le en haut du composant : const [count, setCount] = useState(0).","durationSeconds":900,"preview":False,"position":0,"moduleId":11,"courseId":1,"courseSlug":"introduction-a-react","media":None}
now=datetime.datetime.now(datetime.timezone.utc)
iso=lambda d: d.strftime('%Y-%m-%dT%H:%M:%SZ')
info={"id":5,"title":"Quiz : les fondamentaux","description":"Vérifiez vos connaissances sur les bases de React.","courseId":1,"courseSlug":"introduction-a-react","courseTitle":"Introduction à React","moduleTitle":"Les fondamentaux","questionCount":3,"totalPoints":4,"timeLimitSeconds":600,"maxAttempts":3,"passingScore":70,"attemptsUsed":1,"attemptsLeft":2,"bestPercentage":50.0,"passed":False,"inProgressAttemptId":None,"canStart":True,"blockedReason":None,
 "attempts":[{"id":40,"attemptNumber":1,"status":"SUBMITTED","startedAt":"2026-10-28T10:00:00Z","submittedAt":"2026-10-28T10:06:00Z","score":2,"maxScore":4,"percentage":50.0,"passed":False}]}
qs=[{"id":1,"text":"React est principalement :","type":"SINGLE_CHOICE","points":1,"choices":[{"id":11,"text":"Une bibliothèque pour construire des interfaces"},{"id":12,"text":"Un framework backend"},{"id":13,"text":"Une base de données"}]},
    {"id":2,"text":"Quelles affirmations sur les props sont vraies ?","type":"MULTIPLE_CHOICE","points":2,"choices":[{"id":21,"text":"Elles sont transmises par le composant parent"},{"id":22,"text":"Elles sont en lecture seule dans le composant enfant"},{"id":23,"text":"Elles remplacent l'état local"}]},
    {"id":3,"text":"Le JSX est obligatoire pour utiliser React.","type":"TRUE_FALSE","points":1,"choices":[{"id":31,"text":"Vrai"},{"id":32,"text":"Faux"}]}]
running={"status":"IN_PROGRESS","inProgress":{"id":41,"quizId":5,"quizTitle":"Quiz","attemptNumber":2,"startedAt":iso(now),"deadline":iso(now+datetime.timedelta(seconds=545)),"serverTime":iso(now),"questions":qs},"result":None}
quiz_res={"attempt":{"id":40,"attemptNumber":1,"status":"SUBMITTED","startedAt":"2026-10-28T10:00:00Z","submittedAt":"2026-10-28T10:06:00Z","score":3,"maxScore":4,"percentage":75.0,"passed":True},"quizId":5,"quizTitle":"Quiz","courseSlug":"introduction-a-react","passingScore":70,"showCorrection":True,
 "questions":[{**qs[0],"earnedPoints":1,"correct":True,"selectedChoiceIds":[11],"correctChoiceIds":[11],"explanation":"React est une bibliothèque centrée sur la couche vue."},
              {**qs[1],"earnedPoints":2,"correct":True,"selectedChoiceIds":[21,22],"correctChoiceIds":[21,22],"explanation":None},
              {**qs[2],"earnedPoints":0,"correct":False,"selectedChoiceIds":[31],"correctChoiceIds":[32],"explanation":"Le JSX est du sucre syntaxique pour React.createElement."}]}
finished={"status":"SUBMITTED","inProgress":None,"result":quiz_res}
results={"quizId":5,"title":"Quiz : les fondamentaux","courseId":1,"courseTitle":"Introduction à React","passingScore":70,"attemptCount":14,"learnerCount":9,"averagePercentage":68.4,"passRate":66.7,
 "analysisFrom":6,
 "questions":[
  {"questionId":1,"text":"React est principalement :","successRate":100.0,"type":"SINGLE_CHOICE","answers":14,"discrimination":0.0,"alerts":["TOO_EASY"],
   "choices":[{"choiceId":1,"text":"Une bibliothèque pour construire des interfaces","correct":True,"picked":14,"share":100.0},{"choiceId":2,"text":"Une base de données","correct":False,"picked":0,"share":0.0},{"choiceId":3,"text":"Un langage de programmation","correct":False,"picked":0,"share":0.0}]},
  {"questionId":2,"text":"Quelles affirmations sur les props sont vraies ?","successRate":57.1,"type":"MULTIPLE_CHOICE","answers":14,"discrimination":0.57,"alerts":[],
   "choices":[{"choiceId":4,"text":"Elles sont en lecture seule","correct":True,"picked":12,"share":85.7},{"choiceId":5,"text":"Le parent les transmet à l'enfant","correct":True,"picked":10,"share":71.4},{"choiceId":6,"text":"L'enfant peut les modifier","correct":False,"picked":4,"share":28.6}]},
  {"questionId":3,"text":"Le JSX est obligatoire pour utiliser React.","successRate":28.6,"type":"TRUE_FALSE","answers":14,"discrimination":0.0,"alerts":["TOO_HARD","STRONG_DISTRACTOR"],
   "choices":[{"choiceId":7,"text":"Vrai","correct":False,"picked":10,"share":71.4},{"choiceId":8,"text":"Faux","correct":True,"picked":4,"share":28.6}]}],
 "attempts":[{"learnerName":"Amira Trabelsi","learnerEmail":"apprenant@learnhub.local","attempt":quiz_res["attempt"]},{"learnerName":"Youssef Gharbi","learnerEmail":"youssef@test.tn","attempt":{**info["attempts"][0],"id":39}}]}
certs=[{"code":"LH-2026-7KQ2MX9A","courseId":1,"courseTitle":"Introduction à React","courseSlug":"introduction-a-react","trainerName":"Sami Ben Ali","issuedAt":"2026-10-30T10:00:00Z","finalScore":91.7,"pdfUrl":"/certificates/LH-2026-7KQ2MX9A/pdf","verificationUrl":"http://localhost:3000/certificates/verify/LH-2026-7KQ2MX9A"}]
ver={"code":"LH-2026-7KQ2MX9A","learnerName":"Amira Trabelsi","courseTitle":"Introduction à React","trainerName":"Sami Ben Ali","issuedAt":"2026-10-30T10:00:00Z","finalScore":91.7}
T={"id":2,"firstName":"Sami","lastName":"Ben Ali","bio":None}
def summ6(i,t,slug): return {"id":i,"title":t,"slug":slug,"shortDescription":None,"level":"BEGINNER","status":"PUBLISHED","language":"fr","estimatedDurationMinutes":90,"category":None,"trainer":T,"thumbnailUrl":None,"moduleCount":2,"lessonCount":5,"totalDurationSeconds":3600,"enrollmentCount":12,"publishedAt":"2026-10-20T10:00:00Z","updatedAt":"2026-10-28T10:00:00Z","ratingAverage":4.5,"ratingCount":4}
enr=lambda i,t,slug,p: {"id":i,"course":summ6(i,t,slug),"status":"ACTIVE","progressPercent":p,"enrolledAt":"2026-10-20T10:00:00Z","lastAccessedAt":None,"completedAt":None,"resumeLessonId":3}
weeks=[{"weekStart":d,"count":c} for d,c in zip(["2026-10-05","2026-10-12","2026-10-19","2026-10-26","2026-11-02","2026-11-09","2026-11-16","2026-11-23"],[2,5,3,8,6,11,9,4])]
notifs={"items":[{"id":3,"type":"QUIZ_SUBMITTED","title":"Quiz réussi","message":"Amira Trabelsi a obtenu 100 % à « Quiz : les fondamentaux »","data":{},"read":False,"timestamp":"2026-11-27T09:12:00Z"},{"id":2,"type":"COURSE_COMPLETED","title":"Cours terminé","message":"Youssef Gharbi a terminé « Spring Boot et JAX-RS »","data":{},"read":True,"timestamp":"2026-11-26T16:40:00Z"},{"id":1,"type":"ENROLLMENT_CREATED","title":"Nouvelle inscription","message":"Lina Mansour s'est inscrit à « Introduction à React »","data":{},"read":True,"timestamp":"2026-11-25T08:05:00Z"}],"unreadCount":1}
learner={"resume":enr(1,"Introduction à React","introduction-a-react",60.0),"stats":{"activeCourses":2,"completedCourses":1,"certificates":1,"lessonsCompleted":14,"timeSpentSeconds":15300,"averageQuizScore":86.5},
 "inProgress":[enr(1,"Introduction à React","introduction-a-react",60.0),enr(2,"Spring Boot et JAX-RS","spring",25.0)],
 "recentAttempts":[{"quizId":5,"quizTitle":"Quiz : les fondamentaux","courseTitle":"Introduction à React","courseSlug":"introduction-a-react","percentage":100.0,"passed":True,"submittedAt":"2026-11-26T10:00:00Z"},{"quizId":6,"quizTitle":"Quiz : JAX-RS","courseTitle":"Spring Boot et JAX-RS","courseSlug":"spring","percentage":50.0,"passed":False,"submittedAt":"2026-11-24T10:00:00Z"}],
 "certificates":[{"code":"LH-2026-M6WJTVH5","courseId":3,"courseTitle":"Design d'interfaces accessibles","courseSlug":"d","trainerName":"Sami Ben Ali","issuedAt":"2026-11-20T10:00:00Z","finalScore":91.7,"pdfUrl":"x","verificationUrl":"y"}]}
cs=lambda i,t,st,e,a,p,c,q: {"id":i,"title":t,"slug":"s%d"%i,"status":st,"enrollments":e,"activeLast7Days":a,"averageProgress":p,"completionRate":c,"quizPassRate":q,"averageQuizScore":q}
trainer={"totals":{"courses":3,"publishedCourses":2,"learners":24,"enrollments":31,"completions":7,"averageProgress":48.3,"quizPassRate":71.4},
 "courses":[cs(1,"Introduction à React","PUBLISHED",18,9,55.2,27.8,75.0),cs(2,"Spring Boot et JAX-RS","PUBLISHED",13,4,38.1,15.4,64.3),cs(3,"Docker pour développeurs","DRAFT",0,0,None,None,None)],
 "inactiveLearners":[{"learnerName":"Youssef Gharbi","learnerEmail":"y@t.tn","courseId":2,"courseTitle":"Spring Boot et JAX-RS","courseSlug":"s","progressPercent":20.0,"lastAccessedAt":"2026-11-10T10:00:00Z"}],
 "enrollmentsPerWeek":weeks}
admin={"learners":42,"trainers":5,"admins":1,"disabledUsers":1,"publishedCourses":6,"draftCourses":2,"enrollments":87,"completions":19,"certificates":17,"quizAttempts":143,"signupsPerWeek":weeks,"enrollmentsPerWeek":weeks}
users={"content":[{"id":1,"email":"admin@learnhub.local","firstName":"Admin","lastName":"LearnHub","role":"ADMIN","enabled":True,"createdAt":"2026-10-28T10:00:00Z"},{"id":2,"email":"formateur@learnhub.local","firstName":"Sami","lastName":"Ben Ali","role":"FORMATEUR","enabled":True,"createdAt":"2026-10-28T10:00:00Z"},{"id":3,"email":"apprenant@learnhub.local","firstName":"Amira","lastName":"Trabelsi","role":"APPRENANT","enabled":False,"createdAt":"2026-10-28T10:00:00Z"}],"page":0,"size":20,"totalElements":3,"totalPages":1}
learners=[{"learnerId":3,"name":"Amira Trabelsi","email":"apprenant@learnhub.local","enrolledAt":"2026-10-20T10:00:00Z","lastAccessedAt":"2026-11-26T10:00:00Z","status":"COMPLETED","progressPercent":100.0,"completedLessons":5,"totalLessons":5,"passedQuizzes":1,"totalQuizzes":1,"timeSpentSeconds":5400,"averageQuizScore":100.0,"certificateCode":"LH-2026-M6WJTVH5"},{"learnerId":4,"name":"Youssef Gharbi","email":"y@t.tn","enrolledAt":"2026-10-21T10:00:00Z","lastAccessedAt":"2026-11-10T10:00:00Z","status":"ACTIVE","progressPercent":33.3,"completedLessons":2,"totalLessons":5,"passedQuizzes":0,"totalQuizzes":1,"timeSpentSeconds":1500,"averageQuizScore":50.0,"certificateCode":None}]
dash_detail={"summary":{**summ6(1,"Introduction à React","introduction-a-react"),"status":"PUBLISHED"},"description":None,"thumbnailId":None,"modules":[],"enrolled":False,"canEdit":True,"progress":None}# Payments: a paid course, the simulated checkout, Premium and purchase history
for i, c in enumerate(courses): c["priceCents"] = 1900 if i % 2 else None
trainer["totals"].update(sales=12, revenueCents=22800)
admin.update(revenueCents=41580, premiumSubscribers=3)
pay_config={"provider":"simulated","currency":"eur","premiumMonthlyCents":990}
purchase={"id":7,"type":"COURSE","courseId":1,"courseTitle":"Introduction à React","courseSlug":"introduction-a-react","amountCents":1900,"currency":"eur","provider":"simulated","status":"PENDING","createdAt":"2026-11-27T10:00:00Z","paidAt":None}
paid={**purchase,"status":"PAID","paidAt":"2026-11-27T10:01:00Z"}
purchases=[paid,{**paid,"id":8,"type":"PREMIUM","courseId":None,"courseTitle":None,"courseSlug":None,"amountCents":990}]
subscription={"active":True,"cancelAtPeriodEnd":False,"currentPeriodEnd":"2026-12-27T10:00:00Z","monthlyCents":990,"currency":"eur","provider":"simulated"}
_detail=detail
def detail(enrolled=False,canEdit=False,status="PUBLISHED"):
    d=_detail(enrolled,canEdit,status)
    d["summary"]["priceCents"]=1900
    d["offer"]={"paid":True,"priceCents":1900,"purchased":enrolled,"premium":False,"canLearn":enrolled or canEdit}
    return d
# Lesson Q&A and the trainer's inbox
_tr={"name":"Sami Ben Ali","badge":"TRAINER"}
qa_list={"canAsk":True,"canModerate":False,"items":[
 {"id":31,"lessonId":103,"title":"Pourquoi mon composant ne se met pas à jour ?","body":"J'appelle `setCount(count + 1)` deux fois de suite mais le compteur n'augmente que de 1.","author":{"name":"Amira T.","badge":None},"createdAt":"2026-11-27T09:00:00Z","votes":3,"voted":False,"mine":True,"canDelete":True,"canAccept":True,"resolved":True,"answeredByTrainer":True,
  "answers":[{"id":41,"body":"Les mises à jour sont regroupées : utilisez la forme fonction `setCount(c => c + 1)`.","author":_tr,"createdAt":"2026-11-27T09:20:00Z","accepted":True,"mine":False,"canDelete":False},
             {"id":42,"body":"Merci, ça marche !","author":{"name":"Youssef G.","badge":None},"createdAt":"2026-11-27T09:40:00Z","accepted":False,"mine":False,"canDelete":False}]},
 {"id":32,"lessonId":103,"title":"Peut-on utiliser useState dans une boucle ?","body":"Je veux un état par élément de ma liste.","author":{"name":"Youssef G.","badge":None},"createdAt":"2026-11-26T15:00:00Z","votes":1,"voted":True,"mine":False,"canDelete":False,"canAccept":False,"resolved":False,"answeredByTrainer":False,"answers":[]}]}
qa_inbox=[{"questionId":32,"title":"Peut-on utiliser useState dans une boucle ?","body":"Je veux un état par élément de ma liste.","authorName":"Youssef G.","createdAt":"2026-11-26T15:00:00Z","courseId":1,"courseTitle":"Introduction à React","courseSlug":"introduction-a-react","lessonId":103,"lessonTitle":"useState","answerCount":0,"answered":False}]
# AI quiz drafts
tutor_status={"enabled":True,"provider":"ollama","model":"qwen2.5:3b","maxQuestionLength":2000}
quiz_drafts={"model":"qwen2.5:3b","rejected":1,"questions":[
 {"id":None,"text":"Que renvoie useState ?","type":"SINGLE_CHOICE","points":1,"explanation":"useState renvoie la valeur courante et une fonction pour la modifier.","choices":[
   {"id":None,"text":"Un tableau [valeur, fonction de mise à jour]","correct":True},{"id":None,"text":"Un objet avec get et set","correct":False},
   {"id":None,"text":"Une promesse","correct":False},{"id":None,"text":"La valeur seule","correct":False}]},
 {"id":None,"text":"Appeler un hook dans une condition est autorisé.","type":"TRUE_FALSE","points":1,"explanation":"Les hooks doivent être appelés dans le même ordre à chaque rendu.","choices":[
   {"id":None,"text":"Vrai","correct":False},{"id":None,"text":"Faux","correct":True}]}]}
# Trainer page, announcements, review moderation
trainer_profile={"id":2,"firstName":"Sami","lastName":"Ben Ali","bio":"Développeur front-end depuis dix ans, formateur à l'ESPRIT.\nJ'aime les interfaces accessibles et le code lisible.","memberSince":"2026-09-01T00:00:00Z",
 "courseCount":3,"learners":42,"ratingAverage":4.6,"ratingCount":18,"skills":["React","JavaScript","Accessibilité","Hooks","Tests"],
 "courses":courses[:3],"reviews":[{"review":{"id":1,"authorName":"Amira T.","rating":5,"comment":"Très clair, exemples concrets.","createdAt":"2026-11-20T10:00:00Z","updatedAt":"2026-11-20T10:00:00Z","mine":False},"courseTitle":"Introduction à React","courseSlug":"introduction-a-react"},
  {"review":{"id":2,"authorName":"Youssef G.","rating":4,"comment":"Le module sur les hooks m'a débloqué.","createdAt":"2026-11-18T10:00:00Z","updatedAt":"2026-11-18T10:00:00Z","mine":False},"courseTitle":"Introduction à React","courseSlug":"introduction-a-react"}]}
announcements={"canPost":False,"items":[{"id":1,"title":"Session en direct jeudi à 18 h","body":"Je réponds à vos questions sur **useEffect**. Lien envoyé par e-mail.","authorName":"Sami Ben Ali","createdAt":"2026-11-26T09:00:00Z","recipients":None,"emailed":True}]}
announcements_editor={**announcements,"canPost":True,"items":[{**announcements["items"][0],"recipients":18}]}
admin_reviews={"content":[{"id":1,"rating":1,"comment":"Nul, achetez plutôt mon cours sur www.exemple.tn !!!","authorName":"Karim Spam","authorEmail":"spam@test.tn","courseId":1,"courseTitle":"Introduction à React","courseSlug":"introduction-a-react","updatedAt":"2026-11-27T08:00:00Z"},
 {"id":2,"rating":5,"comment":"Très clair.","authorName":"Amira Trabelsi","authorEmail":"apprenant@learnhub.local","courseId":1,"courseTitle":"Introduction à React","courseSlug":"introduction-a-react","updatedAt":"2026-11-20T10:00:00Z"}],"page":0,"size":20,"totalElements":2,"totalPages":1}

# Lesson notes and similar courses
note={"lessonId":103,"lessonTitle":"useState","content":"[2:15] setCount avec une fonction\nÀ revoir : le regroupement des mises à jour.","updatedAt":"2026-11-27T09:00:00Z"}
notes=[note]
related=courses[1:4]

funnel={"courseId":1,"courseTitle":"Introduction à React","enrolled":24,"finished":7,"inactive":6,"inactiveAfterDays":7,"steps":[
 {"kind":"LESSON","id":1,"title":"Bienvenue","moduleTitle":"Les bases","reached":23,"completed":22,"averageSeconds":240,"stoppedHere":0},
 {"kind":"LESSON","id":2,"title":"Les composants","moduleTitle":"Les bases","reached":21,"completed":19,"averageSeconds":780,"stoppedHere":1},
 {"kind":"LESSON","id":3,"title":"Les props","moduleTitle":"Les bases","reached":19,"completed":16,"averageSeconds":960,"stoppedHere":1},
 {"kind":"QUIZ","id":1,"title":"Quiz des bases","moduleTitle":"Les bases","reached":16,"completed":12,"averageSeconds":None,"stoppedHere":3},
 {"kind":"LESSON","id":4,"title":"L'état avec useState","moduleTitle":"L'interactivité","reached":11,"completed":9,"averageSeconds":1320,"stoppedHere":1},
 {"kind":"LESSON","id":5,"title":"Les effets","moduleTitle":"L'interactivité","reached":8,"completed":7,"averageSeconds":1080,"stoppedHere":0}]}

study_aid={"lessonId":103,"available":True,"stale":False,"canGenerate":True,
 "summary":"Les props sont les paramètres d'un composant React : le parent les transmet, l'enfant les lit sans jamais les modifier. Elles rendent un composant réutilisable dans plusieurs contextes.",
 "keyPoints":["Les props circulent du parent vers l'enfant.","Une prop est en lecture seule.","children contient ce qui est placé entre les balises du composant.","Des valeurs par défaut se donnent dans la déstructuration."],
 "flashcards":[{"question":"Qui transmet les props à un composant ?","answer":"Son composant parent, comme des attributs JSX."},{"question":"Un composant peut-il modifier ses props ?","answer":"Non : elles sont en lecture seule. Pour une valeur qui change, on utilise l'état."},{"question":"Que contient la prop children ?","answer":"Ce qui est placé entre la balise ouvrante et la balise fermante du composant."}],
 "model":"qwen2.5:3b","generatedAt":"2026-11-27T10:00:00Z"}

_people=[{"id":"p%d"%i,"nickname":n} for i,n in enumerate(["Amira","Youssef","Nour","Sami B.","Lina","Karim","Ines","Omar"])]
def _q(reveal, host=True):
    ch=[("Oui, avec this.props =",False,2),("Non, elles sont en lecture seule",True,5),("Seulement dans un effet",False,1)]
    return {"index":1,"text":"Un composant peut-il modifier ses props ?","type":"SINGLE_CHOICE",
            "choices":[{"id":i+1,"text":t,"correct":(c if (host or reveal) else None),"count":(n if reveal else None)} for i,(t,c,n) in enumerate(ch)],
            "explanation":("Les props appartiennent au parent : pour une valeur qui change, on utilise l'état." if reveal else None)}
def live_host(state):
    return {"code":"482913","quizId":5,"quizTitle":"Les fondamentaux de React","state":state,"questionIndex":-1 if state=="LOBBY" else 1,"questionCount":4,
            "participants":_people,"answered":6,"question":_q(state=="REVEAL") if state in ("QUESTION","REVEAL") else None,
            "summary":[{"index":0,"text":"Qu'est-ce que JSX ?","answered":8,"correct":7},{"index":1,"text":"Un composant peut-il modifier ses props ?","answered":8,"correct":5},{"index":2,"text":"À quoi sert useState ?","answered":7,"correct":3}] if state=="ENDED" else [],"version":3}
def live_play(state, joined=True):
    return {"code":"482913","quizTitle":"Les fondamentaux de React","state":state,"questionIndex":1,"questionCount":4,"participantCount":8,
            "nickname":"Amira" if joined else None,"joined":joined,"question":_q(state=="REVEAL",host=False) if state in ("QUESTION","REVEAL") else None,
            "myChoiceIds":[2] if state in ("QUESTION","REVEAL") else [],"myResult":"CORRECT" if state=="REVEAL" else None,"version":3}

exercise={"lessonId":103,"exists":True,
 "instructions":"Écrivez la fonction `carte(props)` qui reçoit un objet `{ titre, duree }` et renvoie le texte « titre : duree min ».\n\n- Si `duree` est absente, utilisez 60 par défaut.\n- Ne modifiez pas l'objet reçu.",
 "starterCode":"function carte(props) {\n  // À vous de jouer\n}\n",
 "tests":"test(\"affiche le titre et la durée\", () => {\n  expect(carte({ titre: \"Git\", duree: 90 })).toBe(\"Git : 90 min\");\n});\n\ntest(\"utilise 60 minutes par défaut\", () => {\n  expect(carte({ titre: \"SQL\" })).toBe(\"SQL : 60 min\");\n});\n",
 "myCode":None,"passed":False,"solution":None}

# Virtual classes: dates relative to the day of the audit, so that they are always to come
import datetime as _dt
def _in(**delta): return (_dt.datetime.now(_dt.timezone.utc) + _dt.timedelta(**delta)).strftime("%Y-%m-%dT%H:%M:%SZ")
def live_class(i, title, joinUrl=None, ended=False, **delta):
    return {"id":i,"courseId":1,"courseTitle":"Introduction à React","courseSlug":"introduction-a-react","title":title,
            "description":"Apportez vos questions sur les props et l'état." if i == 1 else None,"hostName":"Sami Ben Ali",
            "startsAt":_in(**delta),"durationMinutes":60,"joinableAt":_in(**{k: v for k, v in delta.items()}, minutes=-15) if 'minutes' not in delta else _in(minutes=delta['minutes']-15),
            "joinUrl":joinUrl,"ended":ended}
ROOM="https://meet.jit.si/LearnHub-k7m2p9xq4w8n3r6t"
live_classes_editor={"upcoming":[live_class(1,"Séance de questions-réponses",ROOM,days=2),live_class(2,"Atelier : votre premier composant",ROOM,days=9)],
                     "past":[live_class(3,"Présentation du cours",ROOM,True,days=-12)],"canSchedule":True}
my_live_classes=[live_class(4,"Révision avant le quiz",ROOM,minutes=10),live_class(1,"Séance de questions-réponses",None,days=2)]
trainer["upcomingClasses"]=live_classes_editor["upcoming"][:1]
readiness={"canPublish":True,"done":5,"total":9,"items":[{"key":k,"required":r,"done":d} for k,r,d in [
    ("HAS_LESSON",True,True),("MEDIA_COMPLETE",True,True),("SHORT_DESCRIPTION",False,True),("DESCRIPTION",False,True),("COVER",False,False),
    ("CATEGORY",False,True),("OBJECTIVES",False,False),("QUIZ",False,False),("PREVIEW",False,False)]]}
outline={"title":"Les bases de SQL pour analyser des ventes","shortDescription":"Interrogez une base de données et répondez à des questions concrètes.",
 "description":"Un cours pratique pour écrire vos premières requêtes SQL sur des données de ventes.","level":"BEGINNER",
 "objectives":["Écrire une requête SELECT","Filtrer et trier des lignes","Relier deux tables avec une jointure"],"skills":["SQL","Jointures","Agrégats"],
 "modules":[{"title":"Premières requêtes","description":"Lire des données","lessons":[{"title":"SELECT et FROM","summary":"Choisir les colonnes à afficher."},{"title":"Filtrer avec WHERE","summary":"Ne garder que les lignes utiles."}]},
            {"title":"Relier les tables","description":None,"lessons":[{"title":"INNER JOIN","summary":"Associer les ventes et les clients."},{"title":"Compter et regrouper","summary":None}]}],
 "model":"qwen2.5:3b"}
