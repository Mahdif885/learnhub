/**
 * Runs JavaScript exercise code and its tests in a Web Worker: off the page (no access to the DOM or the session
 * token, which lives in the page's storage), and stopped after a time limit so an endless loop cannot freeze the tab.
 *
 * Tests use a small Jest-like vocabulary: test(name, fn), expect(x).toBe / toEqual / toBeTruthy / toBeFalsy /
 * toContain / toThrow. console.log output is collected and shown.
 */

export interface TestResult {
  name: string;
  passed: boolean;
  error: string | null;
}

export interface RunResult {
  /** Syntax error or code that throws before the tests, or the time limit */
  error: string | null;
  tests: TestResult[];
  logs: string[];
  passed: boolean;
}

const WORKER = String.raw`
const format = (v) => {
  if (typeof v === 'string') return JSON.stringify(v);
  if (typeof v === 'function') return 'fonction ' + (v.name || 'anonyme');
  if (v === undefined) return 'undefined';
  try { return JSON.stringify(v); } catch (e) { return String(v); }
};
const plain = (v) => (typeof v === 'string' ? v : format(v));
const equal = (a, b) => {
  if (Object.is(a, b)) return true;
  if (typeof a !== 'object' || typeof b !== 'object' || a === null || b === null) return false;
  if (Array.isArray(a) !== Array.isArray(b)) return false;
  const ka = Object.keys(a), kb = Object.keys(b);
  return ka.length === kb.length && ka.every((k) => equal(a[k], b[k]));
};
const expect = (actual) => {
  const fail = (message) => { throw new Error(message); };
  return {
    toBe: (expected) => Object.is(actual, expected) || fail('Attendu ' + format(expected) + ', obtenu ' + format(actual)),
    toEqual: (expected) => equal(actual, expected) || fail('Attendu ' + format(expected) + ', obtenu ' + format(actual)),
    toBeTruthy: () => actual || fail('Attendu une valeur vraie, obtenu ' + format(actual)),
    toBeFalsy: () => !actual || fail('Attendu une valeur fausse, obtenu ' + format(actual)),
    toContain: (item) => (actual != null && actual.includes(item)) || fail(format(actual) + ' ne contient pas ' + format(item)),
    toThrow: () => {
      try { actual(); } catch (e) { return true; }
      fail('Attendu une erreur, aucune levée');
    },
  };
};
self.onmessage = async (event) => {
  const { code, tests } = event.data;
  const logs = [];
  console.log = (...args) => { if (logs.length < 100) logs.push(args.map(plain).join(' ')); };
  const registered = [];
  const test = (name, fn) => registered.push({ name: String(name), fn });
  let run;
  try {
    run = new Function('test', 'expect', code + '\n;\n' + tests);
  } catch (e) {
    self.postMessage({ error: 'Erreur de syntaxe : ' + e.message, tests: [], logs });
    return;
  }
  try {
    run(test, expect);
  } catch (e) {
    self.postMessage({ error: (e && e.name ? e.name + ' : ' : '') + (e && e.message ? e.message : String(e)), tests: [], logs });
    return;
  }
  const results = [];
  for (const t of registered) {
    try {
      await t.fn();
      results.push({ name: t.name, passed: true, error: null });
    } catch (e) {
      results.push({ name: t.name, passed: false, error: e && e.message ? e.message : String(e) });
    }
  }
  self.postMessage({ error: null, tests: results, logs });
};
`;

export function runExercise(code: string, tests: string, timeoutMs = 3_000): Promise<RunResult> {
  return new Promise((resolve) => {
    const url = URL.createObjectURL(new Blob([WORKER], { type: 'text/javascript' }));
    const worker = new Worker(url);
    const finish = (result: Omit<RunResult, 'passed'>) => {
      window.clearTimeout(timer);
      worker.terminate();
      URL.revokeObjectURL(url);
      resolve({ ...result, passed: !result.error && result.tests.length > 0 && result.tests.every((t) => t.passed) });
    };
    const timer = window.setTimeout(
      () => finish({ error: `Arrêté après ${timeoutMs / 1000} secondes : une boucle sans fin ?`, tests: [], logs: [] }),
      timeoutMs,
    );
    worker.onmessage = (event: MessageEvent<Omit<RunResult, 'passed'>>) => finish(event.data);
    worker.onerror = (event) => {
      event.preventDefault();
      finish({ error: event.message || 'Erreur pendant l’exécution', tests: [], logs: [] });
    };
    worker.postMessage({ code, tests });
  });
}
