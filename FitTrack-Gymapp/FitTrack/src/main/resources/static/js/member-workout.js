(function () {
    "use strict";

    const STORAGE_KEY = null;

    const DEFAULT_DATA = {
        profile: {
            name: "Andi Pratama",
            email: "andi.pratama@fittrack.id",
            phone: "0812-3456-7890",
            goal: "Strength & Hypertrophy",
            currentWeight: 68.5,
            targetWeight: 65.0,
            height: 173,
            membershipPlan: "Premium Member",
            membershipStatus: "Active",
            joinDate: "2026-11-01"
        },
        sessions: [
            {
                id: "w1-d1",
                week: 1,
                day: 1,
                date: "2026-11-02",
                title: "Upper Body Push",
                notes: "Hari pertama minggu pertama — fokus adaptasi teknik dan kontrol repetisi.",
                completed: true,
                exercises: [
                    { id: "ex-101", name: "Bench Press", muscle: "Chest", sets: 3, reps: 10, weightKg: 40, done: true },
                    { id: "ex-102", name: "Shoulder Press", muscle: "Shoulders", sets: 3, reps: 10, weightKg: 25, done: true },
                    { id: "ex-103", name: "Tricep Pushdown", muscle: "Arms", sets: 3, reps: 12, weightKg: 20, done: true }
                ]
            },
            {
                id: "w1-d2",
                week: 1,
                day: 2,
                date: "2026-11-04",
                title: "Lower Body Power",
                notes: "Jaga kedalaman squat dan pemanasan lutut sebelum beban utama.",
                completed: true,
                exercises: [
                    { id: "ex-104", name: "Barbell Squat", muscle: "Legs", sets: 3, reps: 10, weightKg: 50, done: true },
                    { id: "ex-105", name: "Leg Press", muscle: "Legs", sets: 3, reps: 12, weightKg: 80, done: true },
                    { id: "ex-106", name: "Romanian Deadlift", muscle: "Legs", sets: 3, reps: 10, weightKg: 45, done: true }
                ]
            },
            {
                id: "w1-d3",
                week: 1,
                day: 3,
                date: "2026-11-06",
                title: "Back & Biceps",
                notes: "Tarik siku ke belakang secara penuh untuk aktivasi punggung.",
                completed: true,
                exercises: [
                    { id: "ex-107", name: "Lat Pulldown", muscle: "Back", sets: 3, reps: 12, weightKg: 35, done: true },
                    { id: "ex-108", name: "Seated Cable Row", muscle: "Back", sets: 3, reps: 10, weightKg: 35, done: true },
                    { id: "ex-109", name: "Dumbbell Bicep Curl", muscle: "Arms", sets: 3, reps: 12, weightKg: 12, done: true }
                ]
            },
            {
                id: "w2-d1",
                week: 2,
                day: 1,
                date: "2026-11-09",
                title: "Upper Body Push",
                notes: "Progressive overload minggu kedua: tambah 1 set Bench Press & naik beban.",
                completed: true,
                exercises: [
                    { id: "ex-201", name: "Bench Press", muscle: "Chest", sets: 4, reps: 10, weightKg: 45, done: true },
                    { id: "ex-202", name: "Shoulder Press", muscle: "Shoulders", sets: 3, reps: 10, weightKg: 30, done: true },
                    { id: "ex-203", name: "Tricep Pushdown", muscle: "Arms", sets: 3, reps: 12, weightKg: 22.5, done: true }
                ]
            },
            {
                id: "w2-d2",
                week: 2,
                day: 2,
                date: "2026-11-11",
                title: "Lower Body Power",
                notes: "Beban squat dan leg press naik bertahap dengan form tetap rapi.",
                completed: true,
                exercises: [
                    { id: "ex-204", name: "Barbell Squat", muscle: "Legs", sets: 4, reps: 10, weightKg: 55, done: true },
                    { id: "ex-205", name: "Leg Press", muscle: "Legs", sets: 3, reps: 12, weightKg: 90, done: true },
                    { id: "ex-206", name: "Romanian Deadlift", muscle: "Legs", sets: 3, reps: 10, weightKg: 50, done: true }
                ]
            }
        ]
    };

    const EXERCISE_PRESETS = [
        { name: "Bench Press", muscle: "Chest", sets: 3, reps: 10, weightKg: 40 },
        { name: "Incline Dumbbell Press", muscle: "Chest", sets: 3, reps: 10, weightKg: 18 },
        { name: "Barbell Squat", muscle: "Legs", sets: 3, reps: 10, weightKg: 50 },
        { name: "Leg Press", muscle: "Legs", sets: 3, reps: 12, weightKg: 80 },
        { name: "Deadlift", muscle: "Back", sets: 3, reps: 8, weightKg: 60 },
        { name: "Lat Pulldown", muscle: "Back", sets: 3, reps: 12, weightKg: 35 },
        { name: "Barbell Row", muscle: "Back", sets: 3, reps: 10, weightKg: 35 },
        { name: "Shoulder Press", muscle: "Shoulders", sets: 3, reps: 10, weightKg: 25 },
        { name: "Lateral Raise", muscle: "Shoulders", sets: 3, reps: 15, weightKg: 8 },
        { name: "Dumbbell Bicep Curl", muscle: "Arms", sets: 3, reps: 12, weightKg: 12 },
        { name: "Tricep Pushdown", muscle: "Arms", sets: 3, reps: 12, weightKg: 20 }
    ];

    function clone(obj) {
        return JSON.parse(JSON.stringify(obj));
    }

    function escapeHtml(value) {
        return String(value ?? "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function formatKg(value) {
        const num = Number(value) || 0;
        return new Intl.NumberFormat("id-ID", { maximumFractionDigits: 1 }).format(num) + " kg";
    }

    function formatNumber(value) {
        const num = Number(value) || 0;
        return new Intl.NumberFormat("id-ID", { maximumFractionDigits: 1 }).format(num);
    }

    function formatDateId(dateStr) {
        if (!dateStr) return "-";
        const parsed = new Date(dateStr + "T00:00:00");
        if (Number.isNaN(parsed.getTime())) return dateStr;
        return parsed.toLocaleDateString("id-ID", { day: "numeric", month: "short", year: "numeric" });
    }

    function todayIso() {
        const now = new Date();
        const y = now.getFullYear();
        const m = String(now.getMonth() + 1).padStart(2, "0");
        const d = String(now.getDate()).padStart(2, "0");
        return `${y}-${m}-${d}`;
    }

    function uid(prefix) {
        return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 6)}`;
    }

    function loadData() {

        return clone(DEFAULT_DATA);
    }

    function saveData(data) {

        return data;
    }

    function sortSessions(sessions) {
        return [...sessions].sort((a, b) => {
            if (a.week !== b.week) return a.week - b.week;
            return a.day - b.day;
        });
    }

    function calcExerciseVolume(ex) {
        const sets = Math.max(0, Number(ex.sets) || 0);
        const reps = Math.max(0, Number(ex.reps) || 0);
        const weight = Math.max(0, Number(ex.weightKg) || 0);
        return sets * reps * weight;
    }

    function calcExerciseSetLoad(ex) {
        const sets = Math.max(0, Number(ex.sets) || 0);
        const weight = Math.max(0, Number(ex.weightKg) || 0);
        return sets * weight;
    }

    function calcSessionStats(session) {
        const exercises = Array.isArray(session?.exercises) ? session.exercises : [];
        let totalSets = 0;
        let totalReps = 0;
        let totalVolumeKg = 0;
        let totalSetLoadKg = 0;
        let maxWeightKg = 0;
        let completedExercises = 0;

        for (const ex of exercises) {
            const sets = Math.max(0, Number(ex.sets) || 0);
            const reps = Math.max(0, Number(ex.reps) || 0);
            const weight = Math.max(0, Number(ex.weightKg) || 0);
            totalSets += sets;
            totalReps += sets * reps;
            totalVolumeKg += sets * reps * weight;
            totalSetLoadKg += sets * weight;
            if (weight > maxWeightKg) maxWeightKg = weight;
            if (ex.done) completedExercises += 1;
        }

        return {
            totalExercises: exercises.length,
            totalSets,
            totalReps,
            totalVolumeKg,
            totalSetLoadKg,
            maxWeightKg,
            completedExercises
        };
    }

    function getWeeklySummaries(sessions) {
        const sorted = sortSessions(sessions);
        const map = new Map();

        for (const session of sorted) {
            const stats = calcSessionStats(session);
            if (!map.has(session.week)) {
                map.set(session.week, {
                    week: session.week,
                    sessions: [],
                    totalVolumeKg: 0,
                    totalSetLoadKg: 0,
                    totalSets: 0,
                    totalExercises: 0,
                    completedCount: 0
                });
            }
            const bucket = map.get(session.week);
            bucket.sessions.push({ ...session, stats });
            bucket.totalVolumeKg += stats.totalVolumeKg;
            bucket.totalSetLoadKg += stats.totalSetLoadKg;
            bucket.totalSets += stats.totalSets;
            bucket.totalExercises += stats.totalExercises;
            if (session.completed) bucket.completedCount += 1;
        }

        const list = Array.from(map.values()).sort((a, b) => a.week - b.week);
        return list.map((w, idx) => {
            const prev = idx > 0 ? list[idx - 1] : null;
            const avgVolumeKg = w.sessions.length ? w.totalVolumeKg / w.sessions.length : 0;
            const deltaPrevKg = prev ? w.totalVolumeKg - prev.totalVolumeKg : 0;
            const deltaPrevPct = prev && prev.totalVolumeKg > 0
                ? (deltaPrevKg / prev.totalVolumeKg) * 100
                : 0;
            return { ...w, avgVolumeKg, deltaPrevKg, deltaPrevPct };
        });
    }

    function getPersonalRecords(sessions) {
        const prMap = new Map();
        for (const session of sortSessions(sessions)) {
            for (const ex of session.exercises || []) {
                const key = (ex.name || "").trim().toLowerCase();
                if (!key) continue;
                const vol = calcExerciseVolume(ex);
                const weight = Number(ex.weightKg) || 0;
                const existing = prMap.get(key);
                if (!existing) {
                    prMap.set(key, {
                        name: ex.name.trim(),
                        muscle: ex.muscle || "Lainnya",
                        maxWeightKg: weight,
                        maxWeightSession: `Minggu ${session.week} · Hari ${session.day}`,
                        maxVolumeKg: vol,
                        maxVolumeDetail: `${ex.sets}×${ex.reps} @ ${formatKg(weight)}`
                    });
                } else {
                    if (weight > existing.maxWeightKg) {
                        existing.maxWeightKg = weight;
                        existing.maxWeightSession = `Minggu ${session.week} · Hari ${session.day}`;
                    }
                    if (vol > existing.maxVolumeKg) {
                        existing.maxVolumeKg = vol;
                        existing.maxVolumeDetail = `${ex.sets}×${ex.reps} @ ${formatKg(weight)}`;
                    }
                }
            }
        }
        return Array.from(prMap.values()).sort((a, b) => b.maxWeightKg - a.maxWeightKg);
    }

    function getDeltaBadgeInfo(currentVol, baselineVol, baselineLabel) {
        if (baselineVol <= 0) {
            return { text: "Baseline awal", cls: "badge-muted" };
        }
        const diff = currentVol - baselineVol;
        const pct = (diff / baselineVol) * 100;
        const sign = diff > 0 ? "+" : "";
        const formattedDiff = `${sign}${formatNumber(diff)} kg (${sign}${pct.toFixed(1)}%)`;
        if (diff > 0) {
            return { text: `${formattedDiff} vs ${baselineLabel}`, cls: "badge-lime" };
        }
        if (diff < 0) {
            return { text: `${formattedDiff} vs ${baselineLabel}`, cls: "inline-flex items-center px-2.5 py-1 rounded-full text-[11px] font-semibold bg-amber-500/15 text-amber-300" };
        }
        return { text: `Sama dengan ${baselineLabel}`, cls: "badge-muted" };
    }

    function hydrateMemberChrome(data) {
        const sorted = sortSessions(data.sessions);
        const latest = sorted.length ? sorted[sorted.length - 1] : null;
        const latestStats = latest ? calcSessionStats(latest) : null;
        const name = data.profile?.name || "Member FitTrack";
        const initial = name.trim().charAt(0).toUpperCase() || "M";

        const setText = (id, text) => {
            const el = document.getElementById(id);
            if (el) el.textContent = text;
        };

        setText("sidebarMemberName", name);
        setText("sidebarMemberInitial", initial);
        setText("sidebarMemberStatus", `${data.profile?.membershipStatus || "Active"} Member`);
        setText("topbarMemberName", name);
        setText("topbarMemberGoal", data.profile?.goal || "Fitness Member");
        setText("topbarMemberInitial", initial);

        if (latest && latestStats) {
            setText("sidebarLatestVolume", formatKg(latestStats.totalVolumeKg));
            setText("sidebarLatestLabel", `Minggu ${latest.week} · Hari ${latest.day} (${latest.title})`);
        } else {
            setText("sidebarLatestVolume", "0 kg");
            setText("sidebarLatestLabel", "Belum ada sesi");
        }
    }

    function refreshIcons() {
        if (window.lucide) {
            window.lucide.createIcons();
        }
    }

    function showToast(message, isError = false) {
        let toast = document.getElementById("fittrackToast");
        if (!toast) {
            toast = document.createElement("div");
            toast.id = "fittrackToast";
            toast.className = "fixed bottom-5 right-5 z-50 flex items-center gap-2.5 rounded-xl border px-4 py-3 text-sm font-medium shadow-2xl transition-all duration-300 translate-y-4 opacity-0";
            document.body.appendChild(toast);
        }
        toast.className = `fixed bottom-5 right-5 z-50 flex items-center gap-2.5 rounded-xl border px-4 py-3 text-sm font-medium shadow-2xl transition-all duration-300 ${
            isError
                ? "border-red-500/40 bg-[#2C1818] text-red-200"
                : "border-[#B7F36B]/40 bg-[#1B261C] text-[#B7F36B]"
        }`;
        toast.innerHTML = `<span>${escapeHtml(message)}</span>`;
        requestAnimationFrame(() => {
            toast.classList.remove("translate-y-4", "opacity-0");
        });
        clearTimeout(toast._timer);
        toast._timer = setTimeout(() => {
            toast.classList.add("translate-y-4", "opacity-0");
        }, 2800);
    }

    function initDashboardPage() {
        const data = loadData();
        hydrateMemberChrome(data);
        const sorted = sortSessions(data.sessions);
        const weekly = getWeeklySummaries(sorted);
        const firstSession = sorted[0] || null;
        const latestSession = sorted[sorted.length - 1] || null;
        const latestWeek = weekly[weekly.length - 1] || null;

        const firstVol = firstSession ? calcSessionStats(firstSession).totalVolumeKg : 0;
        const latestStats = latestSession ? calcSessionStats(latestSession) : null;

        const greetingEl = document.getElementById("dashboardGreeting");
        if (greetingEl) {
            greetingEl.textContent = `Selamat datang kembali, ${data.profile.name.split(" ")[0]}!`;
        }

        const totalSessionsEl = document.getElementById("dashTotalSessions");
        const totalSessionsSubEl = document.getElementById("dashTotalSessionsSub");
        if (totalSessionsEl) {
            const doneCount = sorted.filter(s => s.completed).length;
            totalSessionsEl.textContent = `${doneCount} Sesi`;
            if (totalSessionsSubEl) {
                totalSessionsSubEl.textContent = latestWeek
                    ? `Aktif di Minggu ke-${latestWeek.week} (${sorted.length} total jadwal)`
                    : "Mulai catat sesi pertamamu";
            }
        }

        const latestVolEl = document.getElementById("dashLatestVolume");
        const latestVolSubEl = document.getElementById("dashLatestVolumeSub");
        if (latestVolEl && latestStats && latestSession) {
            latestVolEl.textContent = formatKg(latestStats.totalVolumeKg);
            if (latestVolSubEl) {
                if (sorted.length > 1 && firstVol > 0) {
                    const diff = latestStats.totalVolumeKg - firstVol;
                    const pct = ((diff / firstVol) * 100).toFixed(1);
                    const sign = diff >= 0 ? "+" : "";
                    latestVolSubEl.textContent = `M${latestSession.week} H${latestSession.day} · ${sign}${pct}% vs M1 H1`;
                } else {
                    latestVolSubEl.textContent = `Minggu ${latestSession.week} · Hari ${latestSession.day}`;
                }
            }
        }

        const weekVolEl = document.getElementById("dashWeekVolume");
        const weekVolSubEl = document.getElementById("dashWeekVolumeSub");
        if (weekVolEl) {
            if (latestWeek) {
                weekVolEl.textContent = formatKg(latestWeek.totalVolumeKg);
                if (weekVolSubEl) {
                    weekVolSubEl.textContent = `Minggu ${latestWeek.week} (${latestWeek.sessions.length} hari latihan · ${latestWeek.totalSets} set)`;
                }
            } else {
                weekVolEl.textContent = "0 kg";
            }
        }

        const weightEl = document.getElementById("dashBodyWeight");
        const weightSubEl = document.getElementById("dashBodyWeightSub");
        if (weightEl) {
            weightEl.textContent = `${formatNumber(data.profile.currentWeight)} kg`;
            if (weightSubEl) {
                weightSubEl.textContent = `Target: ${formatNumber(data.profile.targetWeight)} kg · ${data.profile.membershipStatus}`;
            }
        }

        const latestCard = document.getElementById("dashLatestSessionCard");
        if (latestCard) {
            if (!latestSession) {
                latestCard.innerHTML = `
                    <div class="py-8 text-center">
                        <p class="text-sm text-gray-400">Belum ada sesi latihan tercatat.</p>
                        <a href="/member/workout" class="btn-primary mt-4">Buat Latihan Pertama</a>
                    </div>`;
            } else {
                const rows = latestSession.exercises.map(ex => `
                    <div class="flex items-center justify-between rounded-xl border border-[#29332D] bg-[#141A16] px-3.5 py-2.5">
                        <div class="min-w-0">
                            <p class="truncate text-sm font-medium text-white">${escapeHtml(ex.name)}</p>
                            <p class="text-xs text-gray-400">${escapeHtml(ex.muscle)} · ${ex.sets} set × ${ex.reps} rep @ ${formatKg(ex.weightKg)}</p>
                        </div>
                        <span class="ml-3 shrink-0 text-xs font-bold text-[#B7F36B] tabular-nums">${formatKg(calcExerciseVolume(ex))}</span>
                    </div>
                `).join("");

                latestCard.innerHTML = `
                    <div class="flex flex-wrap items-center justify-between gap-2 border-b border-[#29332D] pb-4">
                        <div>
                            <span class="badge-lime">Minggu ${latestSession.week} · Hari ${latestSession.day}</span>
                            <h4 class="mt-2 text-lg font-bold text-white">${escapeHtml(latestSession.title)}</h4>
                            <p class="text-xs text-gray-400">${formatDateId(latestSession.date)} · ${latestStats.totalExercises} gerakan · ${latestStats.totalSets} set</p>
                        </div>
                        <div class="text-right">
                            <p class="text-[11px] text-gray-400">Total Beban Hari Ini</p>
                            <p class="text-xl font-extrabold text-[#B7F36B] tabular-nums">${formatKg(latestStats.totalVolumeKg)}</p>
                        </div>
                    </div>
                    <div class="mt-4 space-y-2.5">${rows || '<p class="text-xs text-gray-500">Belum ada gerakan.</p>'}</div>
                    <div class="mt-5 flex flex-wrap gap-2">
                        <a href="/member/workout?session=${encodeURIComponent(latestSession.id)}" class="btn-primary flex-1">Kelola Sesi Ini</a>
                        <a href="/member/progress" class="btn-secondary">Detail Progres</a>
                    </div>
                `;
            }
        }

        const timelineStrip = document.getElementById("dashProgressStrip");
        if (timelineStrip) {
            if (!sorted.length) {
                timelineStrip.innerHTML = '<p class="text-sm text-gray-500">Belum ada riwayat progres latihan.</p>';
            } else {
                timelineStrip.innerHTML = sorted.map((s, idx) => {
                    const st = calcSessionStats(s);
                    const delta = idx === 0
                        ? { text: "Hari Pertama (Baseline)", cls: "badge-muted" }
                        : getDeltaBadgeInfo(st.totalVolumeKg, firstVol, "M1 H1");
                    return `
                        <a href="/member/workout?session=${encodeURIComponent(s.id)}"
                           class="group block rounded-2xl border border-[#29332D] bg-[#141A16] p-4 transition hover:border-[#B7F36B]/60 hover:bg-[#19211C]">
                            <div class="flex items-center justify-between gap-2">
                                <span class="text-xs font-bold text-[#B7F36B]">Minggu ${s.week} · Hari ${s.day}</span>
                                <span class="${delta.cls}">${escapeHtml(delta.text)}</span>
                            </div>
                            <h4 class="mt-2 truncate text-base font-semibold text-white group-hover:text-[#B7F36B]">${escapeHtml(s.title)}</h4>
                            <p class="mt-0.5 text-xs text-gray-500">${formatDateId(s.date)} · ${st.totalExercises} gerakan · ${st.totalSets} set</p>
                            <div class="mt-3 flex items-baseline justify-between border-t border-[#232C26] pt-3">
                                <span class="text-xs text-gray-400">Total Beban</span>
                                <span class="text-lg font-bold text-white tabular-nums">${formatKg(st.totalVolumeKg)}</span>
                            </div>
                        </a>
                    `;
                }).join("");
            }
        }

        const canvas = document.getElementById("memberTrendChart");
        if (canvas && window.Chart && sorted.length) {
            const labels = sorted.map(s => `M${s.week} H${s.day}`);
            const volumes = sorted.map(s => calcSessionStats(s).totalVolumeKg);

            new Chart(canvas, {
                type: "line",
                data: {
                    labels,
                    datasets: [{
                        label: "Total Berat Beban (kg)",
                        data: volumes,
                        borderColor: "#B7F36B",
                        backgroundColor: "rgba(183, 243, 107, 0.12)",
                        borderWidth: 2.5,
                        fill: true,
                        tension: 0.35,
                        pointRadius: 5,
                        pointHoverRadius: 7,
                        pointBackgroundColor: "#B7F36B",
                        pointBorderColor: "#101512",
                        pointBorderWidth: 2
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            backgroundColor: "#202923",
                            titleColor: "#FFFFFF",
                            bodyColor: "#B7F36B",
                            borderColor: "#39443B",
                            borderWidth: 1,
                            callbacks: {
                                title: (items) => {
                                    const s = sorted[items[0].dataIndex];
                                    return `Minggu ${s.week} · Hari ${s.day} (${s.title})`;
                                },
                                label: (ctx) => `Total Beban: ${formatKg(ctx.parsed.y)}`
                            }
                        }
                    },
                    scales: {
                        x: {
                            grid: { display: false },
                            ticks: { color: "#929D95" },
                            border: { display: false }
                        },
                        y: {
                            beginAtZero: true,
                            grid: { color: "rgba(146, 157, 149, 0.12)" },
                            ticks: {
                                color: "#929D95",
                                callback: (v) => `${formatNumber(v)} kg`
                            },
                            border: { display: false }
                        }
                    }
                }
            });
        }

        refreshIcons();
    }

    function initWorkoutPage() {
        let data = loadData();
        let sorted = sortSessions(data.sessions);

        const params = new URLSearchParams(window.location.search);
        const requestedId = params.get("session");
        let activeSessionId = (requestedId && sorted.some(s => s.id === requestedId))
            ? requestedId
            : (sorted.length ? sorted[sorted.length - 1].id : null);
        let editingExerciseId = null;

        const sessionListEl = document.getElementById("sessionChipsList");
        const newSessionBtn = document.getElementById("openNewSessionModalBtn");
        const newSessionModal = document.getElementById("newSessionModal");
        const closeModalBtns = document.querySelectorAll("[data-close-session-modal]");
        const newSessionForm = document.getElementById("newSessionForm");
        const addExerciseForm = document.getElementById("addExerciseForm");
        const presetChipsEl = document.getElementById("exercisePresetChips");
        const exListEl = document.getElementById("workoutExercisesList");

        if (presetChipsEl) {
            presetChipsEl.innerHTML = EXERCISE_PRESETS.map((p, idx) => `
                <button type="button" data-preset-idx="${idx}"
                        class="rounded-lg border border-[#303A33] bg-[#141A16] px-2.5 py-1.5 text-xs text-gray-300 transition hover:border-[#B7F36B] hover:text-[#B7F36B]">
                    + ${escapeHtml(p.name)}
                </button>
            `).join("");

            presetChipsEl.addEventListener("click", (e) => {
                const btn = e.target.closest("[data-preset-idx]");
                if (!btn) return;
                const preset = EXERCISE_PRESETS[Number(btn.dataset.presetIdx)];
                if (!preset) return;
                document.getElementById("exName").value = preset.name;
                document.getElementById("exMuscle").value = preset.muscle;
                document.getElementById("exSets").value = preset.sets;
                document.getElementById("exReps").value = preset.reps;
                document.getElementById("exWeight").value = preset.weightKg;
                updateLivePreview();
                document.getElementById("exWeight").focus();
            });
        }

        function updateLivePreview() {
            const sets = Math.max(0, Number(document.getElementById("exSets")?.value) || 0);
            const reps = Math.max(0, Number(document.getElementById("exReps")?.value) || 0);
            const weight = Math.max(0, Number(document.getElementById("exWeight")?.value) || 0);
            const previewEl = document.getElementById("exLivePreview");
            if (previewEl) {
                const vol = sets * reps * weight;
                const setLoad = sets * weight;
                previewEl.innerHTML = `Estimasi beban gerakan: <b class="text-[#B7F36B]">${formatKg(vol)}</b> <span class="text-gray-400">(${sets} set × ${reps} rep × ${formatNumber(weight)} kg · beban set ${formatKg(setLoad)})</span>`;
            }
        }

        ["exSets", "exReps", "exWeight"].forEach(id => {
            const el = document.getElementById(id);
            if (el) el.addEventListener("input", updateLivePreview);
        });
        updateLivePreview();

        function getActiveSession() {
            return data.sessions.find(s => s.id === activeSessionId) || null;
        }

        function persistAndRender() {
            data.sessions = sortSessions(data.sessions);
            sorted = data.sessions;
            saveData(data);
            hydrateMemberChrome(data);
            renderWorkoutWorkspace();
        }

        function renderSessionSelector() {
            if (!sessionListEl) return;
            if (!sorted.length) {
                sessionListEl.innerHTML = '<p class="text-xs text-gray-500">Belum ada sesi latihan. Buat sesi pertamamu sekarang.</p>';
                return;
            }
            sessionListEl.innerHTML = sorted.map(s => {
                const st = calcSessionStats(s);
                const isActive = s.id === activeSessionId;
                return `
                    <button type="button" data-select-session="${escapeHtml(s.id)}"
                            class="flex shrink-0 flex-col items-start rounded-xl border px-3.5 py-2.5 text-left transition ${
                                isActive
                                    ? "border-[#B7F36B] bg-[#233124] shadow-lg shadow-[#B7F36B]/5"
                                    : "border-[#29332D] bg-[#141A16] hover:border-[#4D6150]"
                            }">
                        <div class="flex items-center gap-2">
                            <span class="text-xs font-bold ${isActive ? "text-[#B7F36B]" : "text-gray-300"}">Minggu ${s.week} · Hari ${s.day}</span>
                            ${s.completed ? '<span class="h-2 w-2 rounded-full bg-[#B7F36B]" title="Selesai"></span>' : '<span class="h-2 w-2 rounded-full bg-amber-400" title="Draft"></span>'}
                        </div>
                        <span class="mt-1 max-w-[160px] truncate text-xs font-medium text-white">${escapeHtml(s.title)}</span>
                        <span class="mt-0.5 text-[11px] text-gray-400 tabular-nums">${formatKg(st.totalVolumeKg)}</span>
                    </button>
                `;
            }).join("");
        }

        function renderWorkoutWorkspace() {
            renderSessionSelector();
            const session = getActiveSession();
            const workspaceEl = document.getElementById("workoutActiveWorkspace");
            const emptyStateEl = document.getElementById("workoutEmptyState");

            if (!session) {
                if (workspaceEl) workspaceEl.classList.add("hidden");
                if (emptyStateEl) emptyStateEl.classList.remove("hidden");
                refreshIcons();
                return;
            }
            if (workspaceEl) workspaceEl.classList.remove("hidden");
            if (emptyStateEl) emptyStateEl.classList.add("hidden");

            const stats = calcSessionStats(session);
            const firstSession = sorted[0];
            const firstVol = firstSession ? calcSessionStats(firstSession).totalVolumeKg : 0;

            document.getElementById("activeSessionBadge").textContent = `Minggu ${session.week} · Hari ${session.day}`;
            document.getElementById("activeSessionTitle").textContent = session.title;
            document.getElementById("activeSessionDate").textContent = formatDateId(session.date);

            const statusBtn = document.getElementById("toggleCompleteSessionBtn");
            if (statusBtn) {
                if (session.completed) {
                    statusBtn.innerHTML = `<i data-lucide="check-circle-2" class="h-4 w-4"></i><span>Sesi Selesai</span>`;
                    statusBtn.className = "inline-flex items-center gap-2 rounded-xl bg-[#263B28] border border-[#B7F36B]/40 px-4 py-2 text-xs font-bold text-[#B7F36B] transition hover:bg-[#2E4931]";
                } else {
                    statusBtn.innerHTML = `<i data-lucide="circle-check" class="h-4 w-4"></i><span>Tandai Selesai &amp; Simpan Progres</span>`;
                    statusBtn.className = "btn-primary text-xs";
                }
            }

            const notesInput = document.getElementById("activeSessionNotes");
            if (notesInput && notesInput.value !== (session.notes || "")) {
                notesInput.value = session.notes || "";
            }

            document.getElementById("summaryTotalExercises").textContent = `${stats.totalExercises} Gerakan`;
            document.getElementById("summaryDoneExercises").textContent = `${stats.completedExercises}/${stats.totalExercises} selesai diceklis`;
            document.getElementById("summaryTotalSets").textContent = `${stats.totalSets} Set`;
            document.getElementById("summaryTotalReps").textContent = `${formatNumber(stats.totalReps)} total repetisi`;
            document.getElementById("summaryTotalVolume").textContent = formatKg(stats.totalVolumeKg);
            document.getElementById("summarySetLoad").textContent = `Beban set: ${formatKg(stats.totalSetLoadKg)} · Max ${formatKg(stats.maxWeightKg)}`;

            const deltaEl = document.getElementById("summaryDeltaBadge");
            if (deltaEl) {
                if (session.id === firstSession?.id) {
                    deltaEl.innerHTML = `<span class="badge-muted">Baseline Minggu 1 Hari 1</span>`;
                } else {
                    const info = getDeltaBadgeInfo(stats.totalVolumeKg, firstVol, "M1 H1");
                    deltaEl.innerHTML = `<span class="${info.cls}">${escapeHtml(info.text)}</span>`;
                }
            }

            if (!exListEl) return;
            if (!session.exercises.length) {
                exListEl.innerHTML = `
                    <div class="rounded-2xl border border-dashed border-[#354139] bg-[#141A16] p-8 text-center">
                        <p class="text-sm font-medium text-gray-300">Belum ada gerakan di hari ini.</p>
                        <p class="mt-1 text-xs text-gray-500">Tambahkan gerakan pertamamu menggunakan form di atas untuk menghitung total beban hari ini.</p>
                    </div>
                `;
            } else {
                exListEl.innerHTML = session.exercises.map((ex, idx) => {
                    const vol = calcExerciseVolume(ex);
                    const setLoad = calcExerciseSetLoad(ex);
                    const isEditing = editingExerciseId === ex.id;

                    if (isEditing) {
                        return `
                            <div class="rounded-2xl border border-[#B7F36B] bg-[#172019] p-4">
                                <div class="grid grid-cols-1 gap-3 sm:grid-cols-12">
                                    <div class="sm:col-span-4">
                                        <label class="mb-1 block text-[11px] text-gray-400">Nama Gerakan</label>
                                        <input type="text" data-edit-field="name" value="${escapeHtml(ex.name)}" class="input-field py-2 text-sm">
                                    </div>
                                    <div class="sm:col-span-2">
                                        <label class="mb-1 block text-[11px] text-gray-400">Otot</label>
                                        <select data-edit-field="muscle" class="input-field py-2 text-sm">
                                            ${["Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Full Body", "Lainnya"].map(m =>
                                                `<option value="${m}" ${ex.muscle === m ? "selected" : ""}>${m}</option>`
                                            ).join("")}
                                        </select>
                                    </div>
                                    <div class="sm:col-span-2">
                                        <label class="mb-1 block text-[11px] text-gray-400">Set</label>
                                        <input type="number" min="1" max="30" data-edit-field="sets" value="${ex.sets}" class="input-field py-2 text-sm">
                                    </div>
                                    <div class="sm:col-span-2">
                                        <label class="mb-1 block text-[11px] text-gray-400">Rep</label>
                                        <input type="number" min="1" max="200" data-edit-field="reps" value="${ex.reps}" class="input-field py-2 text-sm">
                                    </div>
                                    <div class="sm:col-span-2">
                                        <label class="mb-1 block text-[11px] text-gray-400">Beban (kg)</label>
                                        <input type="number" min="0" step="0.5" data-edit-field="weightKg" value="${ex.weightKg}" class="input-field py-2 text-sm">
                                    </div>
                                </div>
                                <div class="mt-3 flex justify-end gap-2">
                                    <button type="button" data-cancel-edit class="btn-secondary py-1.5 text-xs">Batal</button>
                                    <button type="button" data-save-edit="${escapeHtml(ex.id)}" class="btn-primary py-1.5 text-xs">Simpan Perubahan</button>
                                </div>
                            </div>
                        `;
                    }

                    return `
                        <div class="rounded-2xl border ${ex.done ? "border-[#39503B] bg-[#162018]" : "border-[#29332D] bg-[#141A16]"} p-4 transition hover:border-[#4D6150]">
                            <div class="flex flex-col justify-between gap-4 md:flex-row md:items-center">
                                <div class="flex items-start gap-3">
                                    <button type="button" data-toggle-ex="${escapeHtml(ex.id)}"
                                            title="Tandai gerakan selesai"
                                            class="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-lg border transition ${
                                                ex.done
                                                    ? "border-[#B7F36B] bg-[#B7F36B] text-[#17210D]"
                                                    : "border-[#3C4A40] bg-[#101512] text-transparent hover:border-[#B7F36B]"
                                            }">
                                        <i data-lucide="check" class="h-4 w-4"></i>
                                    </button>
                                    <div>
                                        <div class="flex flex-wrap items-center gap-2">
                                            <span class="text-xs font-bold text-gray-500">#${idx + 1}</span>
                                            <h4 class="text-base font-bold ${ex.done ? "text-white" : "text-gray-100"}">${escapeHtml(ex.name)}</h4>
                                            <span class="badge-muted">${escapeHtml(ex.muscle || "Lainnya")}</span>
                                        </div>
                                        <div class="mt-2 flex flex-wrap items-center gap-2 text-xs text-gray-300">
                                            <span class="rounded-lg bg-[#202923] px-2.5 py-1 font-medium tabular-nums">${ex.sets} Set</span>
                                            <span class="text-gray-500">×</span>
                                            <span class="rounded-lg bg-[#202923] px-2.5 py-1 font-medium tabular-nums">${ex.reps} Rep</span>
                                            <span class="text-gray-500">×</span>
                                            <span class="rounded-lg bg-[#263B28] px-2.5 py-1 font-bold text-[#B7F36B] tabular-nums">${formatKg(ex.weightKg)}</span>
                                            <span class="text-gray-500 hidden sm:inline">·</span>
                                            <span class="text-gray-400 tabular-nums">Beban set: ${formatKg(setLoad)}</span>
                                        </div>
                                    </div>
                                </div>

                                <div class="flex flex-wrap items-center justify-between gap-3 border-t border-[#263029] pt-3 md:border-t-0 md:pt-0">
                                    <div class="text-left md:text-right">
                                        <p class="text-[11px] text-gray-400">Subtotal Beban</p>
                                        <p class="text-lg font-extrabold text-[#B7F36B] tabular-nums">${formatKg(vol)}</p>
                                    </div>
                                    <div class="flex items-center gap-1.5">
                                        <button type="button" data-bump-weight="${escapeHtml(ex.id)}" data-delta="-2.5"
                                                title="Kurangi 2.5 kg"
                                                class="rounded-lg border border-[#303A33] bg-[#1C241E] px-2 py-1.5 text-xs font-semibold text-gray-300 hover:border-[#B7F36B] hover:text-[#B7F36B]">
                                            -2.5kg
                                        </button>
                                        <button type="button" data-bump-weight="${escapeHtml(ex.id)}" data-delta="2.5"
                                                title="Tambah 2.5 kg (Progressive Overload)"
                                                class="rounded-lg border border-[#303A33] bg-[#1C241E] px-2 py-1.5 text-xs font-semibold text-[#B7F36B] hover:border-[#B7F36B] hover:bg-[#263B28]">
                                            +2.5kg
                                        </button>
                                        <button type="button" data-edit-ex="${escapeHtml(ex.id)}"
                                                title="Edit gerakan"
                                                class="rounded-lg border border-[#303A33] p-1.5 text-gray-400 hover:border-[#B7F36B] hover:text-[#B7F36B]">
                                            <i data-lucide="pencil" class="h-4 w-4"></i>
                                        </button>
                                        <button type="button" data-delete-ex="${escapeHtml(ex.id)}"
                                                title="Hapus gerakan"
                                                class="rounded-lg border border-[#303A33] p-1.5 text-gray-400 hover:border-red-400/60 hover:text-red-300">
                                            <i data-lucide="trash-2" class="h-4 w-4"></i>
                                        </button>
                                    </div>
                                </div>
                            </div>
                        </div>
                    `;
                }).join("");
            }

            document.getElementById("footerTotalDayWeight").textContent = formatKg(stats.totalVolumeKg);
            refreshIcons();
        }

        if (sessionListEl) {
            sessionListEl.addEventListener("click", (e) => {
                const btn = e.target.closest("[data-select-session]");
                if (!btn) return;
                activeSessionId = btn.dataset.selectSession;
                editingExerciseId = null;
                renderWorkoutWorkspace();
            });
        }

        if (exListEl) {
            exListEl.addEventListener("click", (e) => {
                const session = getActiveSession();
                if (!session) return;

                const toggleBtn = e.target.closest("[data-toggle-ex]");
                if (toggleBtn) {
                    const ex = session.exercises.find(x => x.id === toggleBtn.dataset.toggleEx);
                    if (ex) {
                        ex.done = !ex.done;
                        persistAndRender();
                    }
                    return;
                }

                const bumpBtn = e.target.closest("[data-bump-weight]");
                if (bumpBtn) {
                    const ex = session.exercises.find(x => x.id === bumpBtn.dataset.bumpWeight);
                    const delta = Number(bumpBtn.dataset.delta) || 0;
                    if (ex) {
                        ex.weightKg = Math.max(0, Number(ex.weightKg) + delta);
                        persistAndRender();
                    }
                    return;
                }

                const editBtn = e.target.closest("[data-edit-ex]");
                if (editBtn) {
                    editingExerciseId = editBtn.dataset.editEx;
                    renderWorkoutWorkspace();
                    return;
                }

                const cancelBtn = e.target.closest("[data-cancel-edit]");
                if (cancelBtn) {
                    editingExerciseId = null;
                    renderWorkoutWorkspace();
                    return;
                }

                const saveEditBtn = e.target.closest("[data-save-edit]");
                if (saveEditBtn) {
                    const exId = saveEditBtn.dataset.saveEdit;
                    const card = saveEditBtn.closest(".rounded-2xl");
                    const ex = session.exercises.find(x => x.id === exId);
                    if (ex && card) {
                        const name = card.querySelector('[data-edit-field="name"]').value.trim();
                        const muscle = card.querySelector('[data-edit-field="muscle"]').value;
                        const sets = Math.max(1, parseInt(card.querySelector('[data-edit-field="sets"]').value, 10) || 1);
                        const reps = Math.max(1, parseInt(card.querySelector('[data-edit-field="reps"]').value, 10) || 1);
                        const weightKg = Math.max(0, parseFloat(card.querySelector('[data-edit-field="weightKg"]').value) || 0);
                        if (!name) {
                            showToast("Nama gerakan tidak boleh kosong", true);
                            return;
                        }
                        ex.name = name;
                        ex.muscle = muscle;
                        ex.sets = sets;
                        ex.reps = reps;
                        ex.weightKg = weightKg;
                        editingExerciseId = null;
                        persistAndRender();
                        showToast("Gerakan berhasil diperbarui");
                    }
                    return;
                }

                const delBtn = e.target.closest("[data-delete-ex]");
                if (delBtn) {
                    const exId = delBtn.dataset.deleteEx;
                    session.exercises = session.exercises.filter(x => x.id !== exId);
                    persistAndRender();
                    showToast("Gerakan dihapus dari sesi");
                }
            });
        }

        if (addExerciseForm) {
            addExerciseForm.addEventListener("submit", (e) => {
                e.preventDefault();
                const session = getActiveSession();
                if (!session) {
                    showToast("Pilih atau buat hari latihan terlebih dahulu", true);
                    return;
                }
                const name = document.getElementById("exName").value.trim();
                const muscle = document.getElementById("exMuscle").value;
                const sets = Math.max(1, parseInt(document.getElementById("exSets").value, 10) || 1);
                const reps = Math.max(1, parseInt(document.getElementById("exReps").value, 10) || 1);
                const weightKg = Math.max(0, parseFloat(document.getElementById("exWeight").value) || 0);

                if (!name) {
                    showToast("Isi nama gerakan terlebih dahulu", true);
                    return;
                }

                session.exercises.push({
                    id: uid("ex"),
                    name,
                    muscle,
                    sets,
                    reps,
                    weightKg,
                    done: false
                });

                document.getElementById("exName").value = "";
                updateLivePreview();
                persistAndRender();
                showToast(`${name} (${sets}×${reps} @ ${formatKg(weightKg)}) ditambahkan!`);
            });
        }

        const notesEl = document.getElementById("activeSessionNotes");
        if (notesEl) {
            notesEl.addEventListener("change", () => {
                const session = getActiveSession();
                if (!session) return;
                session.notes = notesEl.value.trim();
                saveData(data);
                showToast("Catatan sesi disimpan");
            });
        }

        const toggleCompleteBtn = document.getElementById("toggleCompleteSessionBtn");
        if (toggleCompleteBtn) {
            toggleCompleteBtn.addEventListener("click", () => {
                const session = getActiveSession();
                if (!session) return;
                session.completed = !session.completed;
                if (session.completed && session.exercises.length) {
                    session.exercises.forEach(ex => { ex.done = true; });
                }
                persistAndRender();
                showToast(session.completed ? "Sesi selesai & progres tersimpan!" : "Status sesi diubah ke sedang berjalan");
            });
        }

        const duplicateNextWeekBtn = document.getElementById("duplicateNextWeekBtn");
        if (duplicateNextWeekBtn) {
            duplicateNextWeekBtn.addEventListener("click", () => {
                const session = getActiveSession();
                if (!session) return;
                const targetWeek = session.week + 1;
                const targetDay = session.day;
                const existing = data.sessions.find(s => s.week === targetWeek && s.day === targetDay);
                if (existing) {
                    activeSessionId = existing.id;
                    renderWorkoutWorkspace();
                    showToast(`Minggu ${targetWeek} · Hari ${targetDay} sudah ada, membuka sesi tersebut`);
                    return;
                }
                const newId = `w${targetWeek}-d${targetDay}-${Date.now().toString(36).slice(-3)}`;
                data.sessions.push({
                    id: newId,
                    week: targetWeek,
                    day: targetDay,
                    date: todayIso(),
                    title: session.title,
                    notes: `Lanjutan dari Minggu ${session.week} · Hari ${session.day}`,
                    completed: false,
                    exercises: session.exercises.map(ex => ({
                        ...ex,
                        id: uid("ex"),
                        done: false
                    }))
                });
                activeSessionId = newId;
                persistAndRender();
                showToast(`Program disalin ke Minggu ${targetWeek} · Hari ${targetDay}!`);
            });
        }

        const deleteSessionBtn = document.getElementById("deleteSessionBtn");
        if (deleteSessionBtn) {
            deleteSessionBtn.addEventListener("click", () => {
                const session = getActiveSession();
                if (!session) return;
                data.sessions = data.sessions.filter(s => s.id !== session.id);
                const remaining = sortSessions(data.sessions);
                activeSessionId = remaining.length ? remaining[remaining.length - 1].id : null;
                persistAndRender();
                showToast(`Sesi Minggu ${session.week} Hari ${session.day} dihapus`);
            });
        }

        function openNewSessionModal() {
            if (!newSessionModal) return;
            const latest = sorted.length ? sorted[sorted.length - 1] : null;
            const suggestedWeek = latest ? latest.week : 1;
            const suggestedDay = latest ? latest.day + 1 : 1;

            document.getElementById("newSessionWeek").value = suggestedWeek;
            document.getElementById("newSessionDay").value = suggestedDay;
            document.getElementById("newSessionDate").value = todayIso();
            document.getElementById("newSessionTitle").value = "";

            const copySelect = document.getElementById("newSessionCopyFrom");
            if (copySelect) {
                copySelect.innerHTML = `<option value="">Kosong (mulai dari nol)</option>` +
                    sorted.map(s => `<option value="${escapeHtml(s.id)}">Salin dari Minggu ${s.week} · Hari ${s.day} (${escapeHtml(s.title)})</option>`).join("");
            }

            newSessionModal.classList.remove("hidden");
            newSessionModal.classList.add("flex");
        }

        function closeNewSessionModal() {
            if (!newSessionModal) return;
            newSessionModal.classList.add("hidden");
            newSessionModal.classList.remove("flex");
        }

        if (newSessionBtn) newSessionBtn.addEventListener("click", openNewSessionModal);
        const emptyNewBtn = document.getElementById("emptyCreateSessionBtn");
        if (emptyNewBtn) emptyNewBtn.addEventListener("click", openNewSessionModal);
        closeModalBtns.forEach(btn => btn.addEventListener("click", closeNewSessionModal));

        if (newSessionForm) {
            newSessionForm.addEventListener("submit", (e) => {
                e.preventDefault();
                const week = Math.max(1, parseInt(document.getElementById("newSessionWeek").value, 10) || 1);
                const day = Math.max(1, parseInt(document.getElementById("newSessionDay").value, 10) || 1);
                const date = document.getElementById("newSessionDate").value || todayIso();
                const title = document.getElementById("newSessionTitle").value.trim() || `Latihan Hari ${day}`;
                const copyFromId = document.getElementById("newSessionCopyFrom").value;

                const duplicate = data.sessions.find(s => s.week === week && s.day === day);
                if (duplicate) {
                    activeSessionId = duplicate.id;
                    closeNewSessionModal();
                    renderWorkoutWorkspace();
                    showToast(`Minggu ${week} · Hari ${day} sudah ada, dialihkan ke sesi tersebut`);
                    return;
                }

                const source = copyFromId ? data.sessions.find(s => s.id === copyFromId) : null;
                const newId = `w${week}-d${day}-${Date.now().toString(36).slice(-3)}`;

                data.sessions.push({
                    id: newId,
                    week,
                    day,
                    date,
                    title,
                    notes: "",
                    completed: false,
                    exercises: source
                        ? source.exercises.map(ex => ({ ...ex, id: uid("ex"), done: false }))
                        : []
                });

                activeSessionId = newId;
                closeNewSessionModal();
                persistAndRender();
                showToast(`Sesi Minggu ${week} · Hari ${day} dibuat!`);
            });
        }

        hydrateMemberChrome(data);
        renderWorkoutWorkspace();
    }

    function initProgressPage() {
        const data = loadData();
        hydrateMemberChrome(data);
        const sorted = sortSessions(data.sessions);
        const weekly = getWeeklySummaries(sorted);
        const prs = getPersonalRecords(sorted);

        let selectedWeekFilter = "all";
        let chartMode = "daily";
        let progressChartInstance = null;

        const totalAllVolume = sorted.reduce((acc, s) => acc + calcSessionStats(s).totalVolumeKg, 0);
        const firstSession = sorted[0] || null;
        const latestSession = sorted[sorted.length - 1] || null;
        const firstVol = firstSession ? calcSessionStats(firstSession).totalVolumeKg : 0;
        const latestVol = latestSession ? calcSessionStats(latestSession).totalVolumeKg : 0;

        let bestSession = null;
        let bestVol = -1;
        for (const s of sorted) {
            const v = calcSessionStats(s).totalVolumeKg;
            if (v > bestVol) {
                bestVol = v;
                bestSession = s;
            }
        }

        document.getElementById("progTotalVolume").textContent = formatKg(totalAllVolume);
        document.getElementById("progTotalVolumeSub").textContent = `Akumulasi ${sorted.length} hari latihan (${weekly.length} minggu)`;

        const growthEl = document.getElementById("progGrowthFromStart");
        const growthSubEl = document.getElementById("progGrowthFromStartSub");
        if (firstSession && latestSession && sorted.length > 1 && firstVol > 0) {
            const diff = latestVol - firstVol;
            const pct = (diff / firstVol) * 100;
            const sign = diff >= 0 ? "+" : "";
            growthEl.textContent = `${sign}${pct.toFixed(1)}%`;
            growthSubEl.textContent = `${sign}${formatNumber(diff)} kg (M${firstSession.week}H${firstSession.day} → M${latestSession.week}H${latestSession.day})`;
        } else {
            growthEl.textContent = firstSession ? formatKg(firstVol) : "0 kg";
            growthSubEl.textContent = firstSession ? "Baseline Minggu 1 · Hari 1" : "Belum ada data latihan";
        }

        if (bestSession) {
            document.getElementById("progBestDay").textContent = formatKg(bestVol);
            document.getElementById("progBestDaySub").textContent = `Minggu ${bestSession.week} · Hari ${bestSession.day} (${bestSession.title})`;
        }

        document.getElementById("progBodyWeight").textContent = `${formatNumber(data.profile.currentWeight)} kg`;
        document.getElementById("progTargetWeight").textContent = `Target berat badan: ${formatNumber(data.profile.targetWeight)} kg`;

        const weekFilterBar = document.getElementById("progWeekFilters");
        if (weekFilterBar) {
            const renderFilterButtons = () => {
                weekFilterBar.innerHTML = [
                    `<button type="button" data-week-filter="all" class="${selectedWeekFilter === "all" ? "btn-primary py-1.5 text-xs" : "btn-secondary py-1.5 text-xs"}">Semua Minggu</button>`,
                    ...weekly.map(w =>
                        `<button type="button" data-week-filter="${w.week}" class="${selectedWeekFilter === String(w.week) ? "btn-primary py-1.5 text-xs" : "btn-secondary py-1.5 text-xs"}">Minggu ${w.week}</button>`
                    )
                ].join("");
            };
            renderFilterButtons();
            weekFilterBar.addEventListener("click", (e) => {
                const btn = e.target.closest("[data-week-filter]");
                if (!btn) return;
                selectedWeekFilter = btn.dataset.weekFilter;
                renderFilterButtons();
                renderWeeklyBreakdown();
            });
        }

        function renderChart() {
            const canvas = document.getElementById("progressMainChart");
            if (!canvas || !window.Chart) return;
            if (progressChartInstance) {
                progressChartInstance.destroy();
            }

            if (chartMode === "daily") {
                const labels = sorted.map(s => `Minggu ${s.week} H${s.day}`);
                const values = sorted.map(s => calcSessionStats(s).totalVolumeKg);
                progressChartInstance = new Chart(canvas, {
                    type: "line",
                    data: {
                        labels,
                        datasets: [{
                            label: "Total Beban Harian (kg)",
                            data: values,
                            borderColor: "#B7F36B",
                            backgroundColor: "rgba(183, 243, 107, 0.14)",
                            borderWidth: 2.5,
                            fill: true,
                            tension: 0.35,
                            pointRadius: 5,
                            pointHoverRadius: 7,
                            pointBackgroundColor: "#B7F36B",
                            pointBorderColor: "#101512",
                            pointBorderWidth: 2
                        }]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: {
                            legend: { display: false },
                            tooltip: {
                                backgroundColor: "#202923",
                                titleColor: "#FFFFFF",
                                bodyColor: "#B7F36B",
                                borderColor: "#39443B",
                                borderWidth: 1,
                                callbacks: {
                                    title: (items) => {
                                        const s = sorted[items[0].dataIndex];
                                        return `Minggu ${s.week} · Hari ${s.day} — ${s.title}`;
                                    },
                                    label: (ctx) => `Total Beban Hari Itu: ${formatKg(ctx.parsed.y)}`
                                }
                            }
                        },
                        scales: {
                            x: { grid: { display: false }, ticks: { color: "#929D95" }, border: { display: false } },
                            y: {
                                beginAtZero: true,
                                grid: { color: "rgba(146, 157, 149, 0.12)" },
                                ticks: { color: "#929D95", callback: (v) => `${formatNumber(v)} kg` },
                                border: { display: false }
                            }
                        }
                    }
                });
            } else {
                const labels = weekly.map(w => `Minggu ${w.week}`);
                const values = weekly.map(w => w.totalVolumeKg);
                progressChartInstance = new Chart(canvas, {
                    type: "bar",
                    data: {
                        labels,
                        datasets: [{
                            label: "Total Beban Mingguan (kg)",
                            data: values,
                            backgroundColor: "rgba(183, 243, 107, 0.8)",
                            hoverBackgroundColor: "#B7F36B",
                            borderRadius: 10,
                            maxBarThickness: 56
                        }]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: {
                            legend: { display: false },
                            tooltip: {
                                backgroundColor: "#202923",
                                titleColor: "#FFFFFF",
                                bodyColor: "#B7F36B",
                                borderColor: "#39443B",
                                borderWidth: 1,
                                callbacks: {
                                    label: (ctx) => `Total Beban Mingguan: ${formatKg(ctx.parsed.y)}`
                                }
                            }
                        },
                        scales: {
                            x: { grid: { display: false }, ticks: { color: "#929D95" }, border: { display: false } },
                            y: {
                                beginAtZero: true,
                                grid: { color: "rgba(146, 157, 149, 0.12)" },
                                ticks: { color: "#929D95", callback: (v) => `${formatNumber(v)} kg` },
                                border: { display: false }
                            }
                        }
                    }
                });
            }
        }

        const chartModeBtns = document.querySelectorAll("[data-chart-mode]");
        chartModeBtns.forEach(btn => {
            btn.addEventListener("click", () => {
                chartMode = btn.dataset.chartMode;
                chartModeBtns.forEach(b => {
                    b.className = b.dataset.chartMode === chartMode
                        ? "btn-primary py-1.5 text-xs"
                        : "btn-secondary py-1.5 text-xs";
                });
                renderChart();
            });
        });
        renderChart();

        function renderWeeklyBreakdown() {
            const container = document.getElementById("progWeeklyBreakdown");
            if (!container) return;

            const filtered = selectedWeekFilter === "all"
                ? weekly
                : weekly.filter(w => String(w.week) === selectedWeekFilter);

            if (!filtered.length) {
                container.innerHTML = `
                    <div class="panel text-center py-10">
                        <p class="text-sm text-gray-400">Belum ada catatan latihan untuk ditampilkan.</p>
                        <a href="/member/workout" class="btn-primary mt-4">Atur Latihan Sekarang</a>
                    </div>`;
                return;
            }

            container.innerHTML = filtered.map(w => {
                const weekDeltaHtml = w.week === 1
                    ? `<span class="badge-muted">Minggu Pertama</span>`
                    : (w.deltaPrevKg >= 0
                        ? `<span class="badge-lime">+${formatNumber(w.deltaPrevKg)} kg (+${w.deltaPrevPct.toFixed(1)}%) vs Minggu ${w.week - 1}</span>`
                        : `<span class="inline-flex items-center px-2.5 py-1 rounded-full text-[11px] font-semibold bg-amber-500/15 text-amber-300">${formatNumber(w.deltaPrevKg)} kg (${w.deltaPrevPct.toFixed(1)}%) vs Minggu ${w.week - 1}</span>`);

                const dayCardsHtml = w.sessions.map(s => {
                    const st = s.stats;
                    const isM1H1 = s.week === 1 && s.day === 1;

                    const sameDayWeek1 = sorted.find(x => x.week === 1 && x.day === s.day);
                    const baseline = (s.week > 1 && sameDayWeek1) ? sameDayWeek1 : firstSession;
                    const baselineLabel = baseline ? `M${baseline.week} H${baseline.day}` : "";
                    const baselineVol = baseline ? calcSessionStats(baseline).totalVolumeKg : 0;

                    const deltaInfo = isM1H1
                        ? { text: "Hari Pertama · Baseline", cls: "badge-muted" }
                        : getDeltaBadgeInfo(st.totalVolumeKg, baselineVol, baselineLabel);

                    const exRows = s.exercises.map(ex => `
                        <div class="flex items-center justify-between rounded-xl bg-[#101512] px-3 py-2 text-xs">
                            <div class="min-w-0">
                                <span class="font-semibold text-white">${escapeHtml(ex.name)}</span>
                                <span class="ml-2 text-gray-400">${ex.sets} set × ${ex.reps} rep @ <b class="text-gray-200">${formatKg(ex.weightKg)}</b></span>
                            </div>
                            <span class="ml-3 shrink-0 font-bold text-[#B7F36B] tabular-nums">${formatKg(calcExerciseVolume(ex))}</span>
                        </div>
                    `).join("");

                    return `
                        <div class="rounded-2xl border border-[#29332D] bg-[#141A16] p-5">
                            <div class="flex flex-col justify-between gap-3 border-b border-[#252E28] pb-4 sm:flex-row sm:items-center">
                                <div>
                                    <div class="flex flex-wrap items-center gap-2">
                                        <span class="badge-lime">Minggu ${s.week} · Hari ${s.day}</span>
                                        <span class="${deltaInfo.cls}">${escapeHtml(deltaInfo.text)}</span>
                                    </div>
                                    <h4 class="mt-2 text-lg font-bold text-white">${escapeHtml(s.title)}</h4>
                                    <p class="text-xs text-gray-400">${formatDateId(s.date)} · ${st.totalExercises} gerakan · ${st.totalSets} set · Beban set ${formatKg(st.totalSetLoadKg)}</p>
                                </div>
                                <div class="flex items-center justify-between gap-4 sm:flex-col sm:items-end">
                                    <div class="sm:text-right">
                                        <p class="text-[11px] uppercase tracking-wider text-gray-400">Total Berat Beban Hari Ini</p>
                                        <p class="text-2xl font-extrabold text-[#B7F36B] tabular-nums">${formatKg(st.totalVolumeKg)}</p>
                                    </div>
                                    <a href="/member/workout?session=${encodeURIComponent(s.id)}" class="btn-secondary py-1.5 text-xs">
                                        <i data-lucide="pencil" class="h-3.5 w-3.5"></i>
                                        <span>Edit Latihan</span>
                                    </a>
                                </div>
                            </div>

                            <div class="mt-4 grid grid-cols-1 gap-2 md:grid-cols-2">
                                ${exRows || '<p class="text-xs text-gray-500">Tidak ada gerakan.</p>'}
                            </div>
                            ${s.notes ? `<p class="mt-3 text-xs italic text-gray-400">Catatan: ${escapeHtml(s.notes)}</p>` : ""}
                        </div>
                    `;
                }).join("");

                return `
                    <section class="panel space-y-5">
                        <div class="flex flex-col justify-between gap-3 border-b border-[#29332D] pb-4 md:flex-row md:items-center">
                            <div>
                                <div class="flex flex-wrap items-center gap-2.5">
                                    <h3 class="text-xl font-bold text-white">Minggu Ke-${w.week}</h3>
                                    ${weekDeltaHtml}
                                </div>
                                <p class="mt-1 text-xs text-gray-400">${w.sessions.length} hari latihan · ${w.totalSets} total set · Rata-rata ${formatKg(w.avgVolumeKg)}/hari</p>
                            </div>
                            <div class="rounded-xl border border-[#29332D] bg-[#121814] px-4 py-2.5 text-left md:text-right">
                                <p class="text-[11px] text-gray-400">Total Beban Minggu ${w.week}</p>
                                <p class="text-xl font-extrabold text-white tabular-nums">${formatKg(w.totalVolumeKg)}</p>
                            </div>
                        </div>
                        <div class="space-y-4">${dayCardsHtml}</div>
                    </section>
                `;
            }).join("");

            refreshIcons();
        }

        renderWeeklyBreakdown();

        const prListEl = document.getElementById("progPrList");
        if (prListEl) {
            if (!prs.length) {
                prListEl.innerHTML = '<p class="text-xs text-gray-500">Belum ada rekor gerakan.</p>';
            } else {
                prListEl.innerHTML = prs.map(pr => `
                    <div class="flex items-center justify-between rounded-xl border border-[#29332D] bg-[#141A16] p-3.5">
                        <div class="min-w-0">
                            <p class="truncate text-sm font-bold text-white">${escapeHtml(pr.name)}</p>
                            <p class="text-xs text-gray-400">${escapeHtml(pr.muscle)} · ${escapeHtml(pr.maxWeightSession)}</p>
                        </div>
                        <div class="text-right">
                            <p class="text-base font-extrabold text-[#B7F36B] tabular-nums">${formatKg(pr.maxWeightKg)}</p>
                            <p class="text-[11px] text-gray-400 tabular-nums">Max vol: ${formatKg(pr.maxVolumeKg)}</p>
                        </div>
                    </div>
                `).join("");
            }
        }

        refreshIcons();
    }

    function initProfilePage() {
        const data = loadData();
        hydrateMemberChrome(data);

        const fillForm = () => {
            document.getElementById("profName").value = data.profile.name || "";
            document.getElementById("profEmail").value = data.profile.email || "";
            document.getElementById("profPhone").value = data.profile.phone || "";
            document.getElementById("profGoal").value = data.profile.goal || "Strength & Hypertrophy";
            document.getElementById("profCurrentWeight").value = data.profile.currentWeight ?? 68.5;
            document.getElementById("profTargetWeight").value = data.profile.targetWeight ?? 65;
            document.getElementById("profHeight").value = data.profile.height ?? 173;

            const initials = (data.profile.name || "M").trim().charAt(0).toUpperCase();
            document.getElementById("profAvatar").textContent = initials;
            document.getElementById("profDisplayName").textContent = data.profile.name || "Member FitTrack";
            document.getElementById("profDisplayEmail").textContent = data.profile.email || "";
            document.getElementById("profPlanBadge").textContent = data.profile.membershipPlan || "Premium Member";
            document.getElementById("profJoinDate").textContent = formatDateId(data.profile.joinDate);
            document.getElementById("profTotalSessions").textContent = `${data.sessions.length} Hari Latihan`;
        };
        fillForm();

        const form = document.getElementById("profileForm");
        if (form) {
            form.addEventListener("submit", (e) => {
                e.preventDefault();
                data.profile.name = document.getElementById("profName").value.trim() || "Member FitTrack";
                data.profile.email = document.getElementById("profEmail").value.trim();
                data.profile.phone = document.getElementById("profPhone").value.trim();
                data.profile.goal = document.getElementById("profGoal").value;
                data.profile.currentWeight = parseFloat(document.getElementById("profCurrentWeight").value) || 0;
                data.profile.targetWeight = parseFloat(document.getElementById("profTargetWeight").value) || 0;
                data.profile.height = parseFloat(document.getElementById("profHeight").value) || 0;

                saveData(data);
                hydrateMemberChrome(data);
                fillForm();
                showToast("Profil & target berhasil disimpan!");
            });
        }

        const resetBtn = document.getElementById("resetDemoDataBtn");
        if (resetBtn) {
            resetBtn.addEventListener("click", () => {
                const seeded = clone(DEFAULT_DATA);
                saveData(seeded);
                hydrateMemberChrome(seeded);
                showToast("Data latihan dikembalikan ke data awal (Minggu 1 & 2)");
                setTimeout(() => window.location.reload(), 600);
            });
        }

        refreshIcons();
    }

    document.addEventListener("DOMContentLoaded", () => {
        const page = document.body?.dataset?.page;
        if (page === "member-dashboard") initDashboardPage();
        else if (page === "member-workout") initWorkoutPage();
        else if (page === "member-progress") initProgressPage();
        else if (page === "member-profile") initProfilePage();
    });
})();
