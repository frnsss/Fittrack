const FT = (() => {

  const KEYS = {
    sessions: 'sessions', routines: 'routines', profile: 'profile',
    measures: 'measurements', memberships: 'memberships', customExercises: 'custom-exercises'
  };

  const DEFAULT_GET_TIMEOUT_MS = 10000;
  const DEFAULT_WRITE_TIMEOUT_MS = 15000;

  let activeUserEmail = '';
  const initUser = email => { activeUserEmail = String(email || '').trim().toLowerCase(); };

  const genId = (prefix = 'rec') => {
    const rand = Math.random().toString(36).slice(2, 10);
    return `${prefix}-${Date.now()}-${rand}`;
  };

  const escapeHtml = val => String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');

  const createApiError = (message, meta = {}) => {
    const err = new Error(message);
    err.status = meta.status ?? 0;
    err.code = meta.code || 'API_ERROR';
    err.isTimeout = Boolean(meta.isTimeout);
    err.isAuth = Boolean(meta.isAuth);
    err.isNetwork = Boolean(meta.isNetwork);
    return err;
  };

  const parseErrorBody = async (res, url) => {
    const status = res.status;
    let detail = '';
    try {
      const text = await res.text();
      if (text) {
        try {
          const parsed = JSON.parse(text);
          if (parsed && (parsed.error || parsed.message)) {
            detail = String(parsed.error || parsed.message);
          }
        } catch (_) {
          const clean = text.trim();
          if (clean && clean.length < 240 && !clean.startsWith('<')) {
            detail = clean;
          }
        }
      }
    } catch (_) {}

    if (status === 401) {
      return createApiError(detail || 'Sesi login berakhir (401). Silakan login kembali.', { status, code: 'UNAUTHORIZED', isAuth: true });
    }
    if (status === 403) {
      return createApiError(detail || 'Akses ditolak untuk akun ini (403).', { status, code: 'FORBIDDEN', isAuth: true });
    }
    if (status === 404) {
      return createApiError(detail || `Endpoint tidak ditemukan (404): ${url}`, { status, code: 'NOT_FOUND' });
    }
    if (status >= 500) {
      return createApiError(detail || `Terjadi kesalahan server/database (HTTP ${status}).`, { status, code: 'SERVER_ERROR' });
    }
    return createApiError(detail || `Permintaan gagal (HTTP ${status}) pada ${url}.`, { status, code: 'HTTP_ERROR' });
  };

  const request = async (method, url, body, options = {}) => {
    const timeoutMs = options.timeoutMs || (method === 'GET' ? DEFAULT_GET_TIMEOUT_MS : DEFAULT_WRITE_TIMEOUT_MS);
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);

    const headers = { 'Accept': 'application/json' };
    if (body !== undefined) headers['Content-Type'] = 'application/json';

    let res;
    try {
      res = await fetch(url, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
        credentials: 'same-origin',
        cache: 'no-store',
        signal: controller.signal
      });
    } catch (err) {
      clearTimeout(timer);
      if (err && err.name === 'AbortError') {
        throw createApiError(
          `Permintaan melebihi batas waktu (${Math.round(timeoutMs / 1000)} detik) pada ${url}. Server atau database lambat merespons.`,
          { code: 'TIMEOUT', isTimeout: true }
        );
      }
      if (typeof navigator !== 'undefined' && navigator.onLine === false) {
        throw createApiError('Koneksi jaringan sedang offline. Periksa koneksi internet/LAN Anda.', { code: 'OFFLINE', isNetwork: true });
      }
      throw createApiError(
        `Gagal menghubungi server (${url}): ${(err && err.message) ? err.message : 'koneksi terputus atau ditolak'}.`,
        { code: 'NETWORK_ERROR', isNetwork: true }
      );
    }

    try {
      if (!res.ok) {
        throw await parseErrorBody(res, url);
      }
      if (res.status === 204) return null;

      const contentType = res.headers.get('content-type') || '';
      const rawText = await res.text();
      if (!rawText) return null;

      if (contentType.includes('text/html') && (res.redirected || rawText.includes('/login') || rawText.includes('id="loginForm"'))) {
        throw createApiError('Sesi login berakhir. Silakan login kembali.', { status: 401, code: 'SESSION_EXPIRED', isAuth: true });
      }

      try {
        return JSON.parse(rawText);
      } catch (parseErr) {
        throw createApiError(`Respons server tidak berformat JSON yang valid pada ${url}.`, { status: res.status, code: 'INVALID_JSON' });
      }
    } finally {
      clearTimeout(timer);
    }
  };

  const load = async type => {
    const data = await request('GET', '/api/member/data/' + type);
    return Array.isArray(data) ? data : [];
  };
  const save = (type, value) => request('PUT', '/api/member/data/' + type, value);
  const saveOne = (type, item) => request('POST', '/api/member/data/' + type, item);
  const updateOne = (type, id, item) => request('PUT', '/api/member/data/' + type + '/' + encodeURIComponent(String(id)), item);
  const deleteOne = (type, id) => request('DELETE', '/api/member/data/' + type + '/' + encodeURIComponent(String(id)));

  const EXERCISES = [

    { id:'bench_press',      name:'Bench Press',         muscle:'Chest',     equipment:'Barbell',    primary:['Pectoralis Major'], secondary:['Triceps','Front Delt'] },
    { id:'incline_press',    name:'Incline Press',       muscle:'Chest',     equipment:'Barbell',    primary:['Upper Chest'],      secondary:['Triceps','Front Delt'] },
    { id:'cable_fly',        name:'Cable Fly',           muscle:'Chest',     equipment:'Cable',      primary:['Pectoralis Major'], secondary:['Front Delt'] },
    { id:'push_up',          name:'Push Up',             muscle:'Chest',     equipment:'Bodyweight', primary:['Chest'],            secondary:['Triceps','Core'] },
    { id:'dumbbell_press',   name:'Dumbbell Press',      muscle:'Chest',     equipment:'Dumbbell',   primary:['Chest'],            secondary:['Triceps'] },

    { id:'deadlift',         name:'Deadlift',            muscle:'Back',      equipment:'Barbell',    primary:['Erector Spinae','Glutes'], secondary:['Hamstrings','Traps'] },
    { id:'pull_up',          name:'Pull Up',             muscle:'Back',      equipment:'Bodyweight', primary:['Latissimus Dorsi'], secondary:['Biceps','Rear Delt'] },
    { id:'barbell_row',      name:'Barbell Row',         muscle:'Back',      equipment:'Barbell',    primary:['Latissimus Dorsi','Mid Traps'], secondary:['Biceps'] },
    { id:'lat_pulldown',     name:'Lat Pulldown',        muscle:'Back',      equipment:'Machine',    primary:['Latissimus Dorsi'], secondary:['Biceps'] },
    { id:'cable_row',        name:'Seated Cable Row',    muscle:'Back',      equipment:'Cable',      primary:['Mid Back'],         secondary:['Biceps','Lats'] },

    { id:'ohp',              name:'Overhead Press',      muscle:'Shoulders', equipment:'Barbell',    primary:['Front Delt','Mid Delt'], secondary:['Triceps'] },
    { id:'lateral_raise',    name:'Lateral Raise',       muscle:'Shoulders', equipment:'Dumbbell',   primary:['Mid Delt'],         secondary:[] },
    { id:'face_pull',        name:'Face Pull',           muscle:'Shoulders', equipment:'Cable',      primary:['Rear Delt','Rotator Cuff'], secondary:['Traps'] },
    { id:'rear_delt_fly',    name:'Rear Delt Fly',       muscle:'Shoulders', equipment:'Dumbbell',   primary:['Rear Delt'],        secondary:['Mid Traps'] },

    { id:'barbell_curl',     name:'Barbell Curl',        muscle:'Biceps',    equipment:'Barbell',    primary:['Biceps Brachii'],   secondary:['Brachialis'] },
    { id:'hammer_curl',      name:'Hammer Curl',         muscle:'Biceps',    equipment:'Dumbbell',   primary:['Brachialis','Biceps'], secondary:[] },
    { id:'tricep_pushdown',  name:'Tricep Pushdown',     muscle:'Triceps',   equipment:'Cable',      primary:['Triceps'],          secondary:[] },
    { id:'skull_crusher',    name:'Skull Crusher',       muscle:'Triceps',   equipment:'Barbell',    primary:['Triceps'],          secondary:[] },

    { id:'squat',            name:'Squat',               muscle:'Legs',      equipment:'Barbell',    primary:['Quadriceps','Glutes'], secondary:['Hamstrings','Core'] },
    { id:'leg_press',        name:'Leg Press',           muscle:'Legs',      equipment:'Machine',    primary:['Quadriceps','Glutes'], secondary:['Hamstrings'] },
    { id:'rdl',              name:'Romanian Deadlift',   muscle:'Legs',      equipment:'Barbell',    primary:['Hamstrings','Glutes'], secondary:['Erector Spinae'] },
    { id:'leg_curl',         name:'Leg Curl',            muscle:'Legs',      equipment:'Machine',    primary:['Hamstrings'],       secondary:[] },
    { id:'calf_raise',       name:'Calf Raise',          muscle:'Legs',      equipment:'Machine',    primary:['Gastrocnemius'],    secondary:['Soleus'] },
    { id:'lunges',           name:'Lunges',              muscle:'Legs',      equipment:'Dumbbell',   primary:['Quadriceps','Glutes'], secondary:['Hamstrings'] },

    { id:'plank',            name:'Plank',               muscle:'Core',      equipment:'Bodyweight', primary:['Transverse Abdominis'], secondary:['Obliques'] },
    { id:'crunch',           name:'Crunch',              muscle:'Core',      equipment:'Bodyweight', primary:['Rectus Abdominis'], secondary:[] },
    { id:'ab_wheel',         name:'Ab Wheel Rollout',    muscle:'Core',      equipment:'Other',      primary:['Core','Lats'],      secondary:['Shoulders'] },
  ];

  const getSessions = () => load(KEYS.sessions);
  const saveSessions = arr => save(KEYS.sessions, arr);
  const addSession = s => {
    const payload = {
      ...s,
      id: s.id || genId('sess'),
      date: s.date || todayStr(),
      createdAt: s.createdAt || new Date().toISOString()
    };
    return saveOne(KEYS.sessions, payload);
  };
  const updateSession = async (id, patch) => {
    const list = await getSessions();
    const existing = list.find(s => String(s.id) === String(id)) || {};
    return updateOne(KEYS.sessions, id, { ...existing, ...patch, id });
  };
  const deleteSession = id => deleteOne(KEYS.sessions, id);
  const getLastSession = async () => {
    const a = await getSessions();
    return a.length ? a[0] : null;
  };

  const getRoutines = () => load(KEYS.routines);
  const saveRoutines = arr => save(KEYS.routines, arr);
  const addRoutine = r => {
    const payload = {
      ...r,
      id: r.id || genId('rout'),
      createdAt: r.createdAt || new Date().toISOString()
    };
    return saveOne(KEYS.routines, payload);
  };
  const updateRoutine = async (id, patch) => {
    const list = await getRoutines();
    const existing = list.find(r => String(r.id) === String(id)) || {};
    return updateOne(KEYS.routines, id, { ...existing, ...patch, id });
  };
  const deleteRoutine = id => deleteOne(KEYS.routines, id);

  const getProfile = async () => {
    const data = await request('GET', '/api/member/profile');
    return data || { name: 'Member FitTrack', goal: 'Build Muscle', unit: 'kg', height: 170, weight: 70, age: 25, gender: 'male', restTimerSecs: 90 };
  };
  const saveProfile = p => request('POST', '/api/member/profile', p);

  const getMeasurements = () => load(KEYS.measures);
  const addMeasurement = m => {
    const payload = {
      ...m,
      id: m.id || genId('meas'),
      date: m.date || todayStr(),
      createdAt: m.createdAt || new Date().toISOString()
    };
    return saveOne(KEYS.measures, payload);
  };
  const deleteMeasurement = id => deleteOne(KEYS.measures, id);

  const getCustomExercises = () => load(KEYS.customExercises);
  const saveCustomExercises = arr => save(KEYS.customExercises, arr);
  const addCustomExercise = ex => {
    const payload = {
      ...ex,
      id: ex.id || genId('cex'),
      equipment: ex.equipment || 'Custom'
    };
    return saveOne(KEYS.customExercises, payload);
  };

  const resetWorkoutData = () => request('DELETE', '/api/member/data/reset');

  const calcVolume = session => {
    if (!session || !Array.isArray(session.exercises)) return 0;
    return session.exercises.reduce((total, ex) => {
      return total + (Array.isArray(ex.sets) ? ex.sets : []).reduce((s, set) => {
        return s + (parseFloat(set.weight) || 0) * (parseInt(set.reps, 10) || 0);
      }, 0);
    }, 0);
  };

  const calc1RM = (weight, reps) => {
    if (!weight || !reps) return 0;
    return Math.round(weight * (1 + reps / 30));
  };

  const calcMuscleFrequency = (sessions = []) => {
    const freq = {};
    (Array.isArray(sessions) ? sessions : []).forEach(s => {
      (Array.isArray(s.exercises) ? s.exercises : []).forEach(ex => {
        const def = EXERCISES.find(e => e.id === ex.exerciseId);
        const muscle = def ? def.muscle : (ex.muscle || 'Other');
        freq[muscle] = (freq[muscle] || 0) + 1;
      });
    });
    return freq;
  };

  const calcPersonalRecords = (sessions = []) => {
    const prs = {};
    (Array.isArray(sessions) ? sessions : []).forEach(s => {
      (Array.isArray(s.exercises) ? s.exercises : []).forEach(ex => {
        (Array.isArray(ex.sets) ? ex.sets : []).forEach(set => {
          const w = parseFloat(set.weight) || 0;
          const r = parseInt(set.reps, 10) || 0;
          const vol = w * r;
          if (!ex.exerciseId) return;
          if (!prs[ex.exerciseId] || prs[ex.exerciseId].volume < vol) {
            prs[ex.exerciseId] = { weight: w, reps: r, volume: vol, date: s.date, name: ex.name || '' };
          }
        });
      });
    });
    return prs;
  };

  const toLocalDateStr = d => {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  };

  const calcWeeklyVolume = (sessions = []) => {
    const now = new Date();
    const start = new Date(now);
    start.setDate(now.getDate() - 6);
    const days = {};
    for (let d = new Date(start); d <= now; d.setDate(d.getDate() + 1)) {
      days[toLocalDateStr(d)] = 0;
    }
    (Array.isArray(sessions) ? sessions : []).forEach(s => {
      const d = s.date ? String(s.date).slice(0, 10) : null;
      if (d && Object.prototype.hasOwnProperty.call(days, d)) days[d] += calcVolume(s);
    });
    return days;
  };

  const getMuscleFrequency = async () => calcMuscleFrequency(await getSessions());
  const getPersonalRecords = async () => {
    const data = await request('GET', '/api/member/data/personal-records');
    return Array.isArray(data) ? data : [];
  };
  const getWeeklyVolume = async () => calcWeeklyVolume(await getSessions());

  const MEMBERSHIP_PLANS = [
    {
      id: 'silver',
      jenisKartu: 'Silver',
      title: 'Silver Member',
      harga: '100K',
      hargaAngka: 100000,
      hargaLabel: 'Rp 100.000',
      masaMember: '1 Bulan',
      durasiHari: 30,
      subtitle: '1 Bulan (30 Hari)',
      benefits: ['Akses penuh area gym reguler', 'Gratis loker & ruang ganti', 'Akses alat kardio & free weights'],
      terms: 'Berlaku 30 hari kalender sejak tanggal aktivasi. Tidak dapat dipindahtangankan.'
    },
    {
      id: 'premium',
      jenisKartu: 'Premium',
      title: 'Premium Member',
      harga: '500K',
      hargaAngka: 500000,
      hargaLabel: 'Rp 500.000',
      masaMember: '6 Bulan',
      durasiHari: 180,
      subtitle: '6 Bulan (180 Hari)',
      benefits: ['Akses gym 24/7 semua zona', 'Gratis loker premium & ruang ganti', 'Akses penuh zona kekuatan & fungsional'],
      terms: 'Berlaku 180 hari kalender sejak aktivasi. Tidak dapat dipindahtangankan.'
    },
    {
      id: 'platinum',
      jenisKartu: 'Platinum',
      title: 'Platinum Member',
      harga: '1JT',
      hargaAngka: 1000000,
      hargaLabel: 'Rp 1.000.000',
      masaMember: '1 Tahun',
      durasiHari: 365,
      subtitle: '1 Tahun (365 Hari)',
      benefits: ['Akses VIP seluruh cabang 24/7', 'Akses sauna, handuk & loker eksklusif', 'Akses penuh seluruh fasilitas & alat VIP'],
      terms: 'Berlaku 365 hari kalender sejak aktivasi. Bebas biaya administrasi.'
    }
  ];

  const getMemberships = () => load(KEYS.memberships);

  const addMembership = tx => {
    const payload = {
      ...tx,
      id: tx.id || genId('mem'),
      createdAt: tx.createdAt || new Date().toISOString(),
      status: tx.status || 'Aktif / Lunas'
    };
    return saveOne(KEYS.memberships, payload);
  };

  const getActiveMembership = async () => {
    const arr = await getMemberships();
    if (!arr.length) return null;
    const active = arr.find(m => m.isActive !== false && (m.status || '').toLowerCase().includes('aktif'));
    if (!active) return null;
    let sisaHari = null;
    if (active.endDateISO) {
      const diff = Math.ceil((new Date(active.endDateISO) - new Date()) / 86400000);
      sisaHari = Math.max(0, diff);
    }
    return { ...active, sisaHari };
  };

  const revokeMemberships = async () => {
    try {
      const arr = await getMemberships();
      const activeItems = arr.filter(m => m.isActive !== false && (m.status || '').toLowerCase().includes('aktif'));
      if (!activeItems.length) return;
      await Promise.all(activeItems.map(m =>
        updateOne(KEYS.memberships, m.id, { ...m, isActive: false, status: 'revoked' })
      ));
    } catch (_) {

    }
  };

  const fmtDateShort = dateObj => {
    return dateObj.toLocaleDateString('id-ID', { day: 'numeric', month: 'short', year: 'numeric' });
  };

  const todayStr = () => toLocalDateStr(new Date());
  const fmtDate = str => {
    if (!str) return '';
    const d = new Date(str);
    if (Number.isNaN(d.getTime())) return str;
    return d.toLocaleDateString('id-ID', { day:'numeric', month:'short', year:'numeric' });
  };

  return {
    EXERCISES, KEYS, MEMBERSHIP_PLANS, initUser, request, genId, escapeHtml,
    getSessions, saveSessions, addSession, updateSession, deleteSession, getLastSession,
    getRoutines, saveRoutines, addRoutine, updateRoutine, deleteRoutine,
    getProfile, saveProfile,
    getMeasurements, addMeasurement, deleteMeasurement,
    getCustomExercises, saveCustomExercises, addCustomExercise,
    resetWorkoutData,
    getMemberships, addMembership, getActiveMembership, revokeMemberships, fmtDateShort,
    calcVolume, calc1RM, calcMuscleFrequency, calcPersonalRecords, calcWeeklyVolume,
    getMuscleFrequency, getPersonalRecords, getWeeklyVolume,
    todayStr, fmtDate,
  };
})();
