import React, { useEffect, useMemo, useState } from "react";

/**
 * Config
 * If REACT_APP_API_BASE_URL is not set in .env, it falls back to localhost.
 */
const API_BASE =
    process.env.REACT_APP_API_BASE_URL ??
    "http://localhost:8080/react_example_api_war_exploded";
const DRIVER_ID = 1;

/** Types that match your schedule shape: day -> hour -> {0:boolean, 30:boolean} */
type HalfHourFlags = { 0: boolean; 30: boolean };
type DayHours = Record<string, HalfHourFlags>; // "0".."23"
type ScheduleDTO = Record<string, DayHours>; // "1".."7"

/** UI model for a window */
type WindowInput = {
    day: number; // 1..7
    startHour: number; // 0..23
    startMin: 0 | 30;
    endHour: number; // 0..23
    endMin: 0 | 30;
};

/** Toasts */
type ToastKind = "success" | "error";
type Toast = { id: number; kind: ToastKind; text: string };

function ToastHost({ toasts, remove }: { toasts: Toast[]; remove: (id: number) => void }) {
    // simple fade/slide animation via inline styles
    return (
        <div
            aria-live="polite"
            aria-atomic="true"
            style={{
                position: "fixed",
                top: 20,
                right: 20,
                display: "flex",
                flexDirection: "column",
                gap: 10,
                zIndex: 1000,
            }}
        >
            {toasts.map((t) => (
                <div
                    key={t.id}
                    role={t.kind === "error" ? "alert" : "status"}
                    style={{
                        minWidth: 260,
                        maxWidth: 380,
                        padding: "12px 14px",
                        borderRadius: 10,
                        boxShadow: "0 8px 24px rgba(0,0,0,0.2)",
                        color: "#0b2e13",
                        background: t.kind === "success" ? "linear-gradient(0deg,#d1fae5,#ecfdf5)" : "linear-gradient(0deg,#fee2e2,#fef2f2)",
                        border: `1px solid ${t.kind === "success" ? "#34d399" : "#f87171"}`,
                        transition: "transform 200ms ease, opacity 200ms ease",
                    }}
                >
                    <div style={{ fontWeight: 600, marginBottom: 4, color: t.kind === "success" ? "#065f46" : "#7f1d1d" }}>
                        {t.kind === "success" ? "Success" : "Error"}
                    </div>
                    <div style={{ color: t.kind === "success" ? "#064e3b" : "#991b1b" }}>{t.text}</div>
                    <button
                        onClick={() => remove(t.id)}
                        aria-label="Dismiss"
                        style={{
                            marginTop: 8,
                            background: "transparent",
                            border: 0,
                            color: t.kind === "success" ? "#065f46" : "#7f1d1d",
                            cursor: "pointer",
                            padding: 0,
                            textDecoration: "underline",
                            fontSize: 12,
                        }}
                    >
                        Dismiss
                    </button>
                </div>
            ))}
        </div>
    );
}

/** Constants */
const DAYS = [
    { label: "Monday", value: 1 },
    { label: "Tuesday", value: 2 },
    { label: "Wednesday", value: 3 },
    { label: "Thursday", value: 4 },
    { label: "Friday", value: 5 },
    { label: "Saturday", value: 6 },
    { label: "Sunday", value: 7 },
];
const HOURS = Array.from({ length: 24 }, (_, i) => i);

/** Helpers */
const pad = (n: number) => (n < 10 ? `0${n}` : `${n}`);
const toHHMM = (h: number, m: number) => `${pad(h)}:${pad(m)}`;

/** Validate a single window according to Part 1B rules */
function validate(w: WindowInput): string | null {
    if (w.day < 1 || w.day > 7) return "Day must be 1–7.";
    if (w.startHour < 0 || w.startHour > 23 || w.endHour < 0 || w.endHour > 23)
        return "Hour must be 0–23.";
    if (!(w.startMin === 0 || w.startMin === 30) || !(w.endMin === 0 || w.endMin === 30))
        return "Minute must be 0 or 30.";
    const s = w.startHour * 60 + w.startMin;
    const e = w.endHour * 60 + w.endMin;
    if (s > e) return "Start time must be before End time.";
    if (s === e) return "Window must be at least 30 minutes.";
    return null;
}

/** Convert GET /schedule to windows using inclusive end: [start, last_true] */
function scheduleToWindows(s: ScheduleDTO): WindowInput[] {
    const out: WindowInput[] = [];

    for (let day = 1; day <= 7; day++) {
        const hours = s?.[String(day)];
        if (!hours) continue;

        type Step = { h: number; m: 0 | 30; on: boolean };
        const steps: Step[] = [];

        for (let h = 0; h <= 23; h++) {
            const flags = (hours as any)?.[String(h)] as HalfHourFlags | undefined;
            steps.push({ h, m: 0, on: !!flags?.[0] });
            steps.push({ h, m: 30, on: !!flags?.[30] });
        }

        let runStart: { h: number; m: 0 | 30 } | null = null;

        const push = (start: { h: number; m: 0 | 30 }, end: { h: number; m: 0 | 30 }) => {
            out.push({
                day,
                startHour: start.h,
                startMin: start.m,
                endHour: end.h,
                endMin: end.m,
            });
        };

        for (let i = 0; i < steps.length; i++) {
            const cur = steps[i];
            const isLast = i === steps.length - 1;
            const nextOn = !isLast ? steps[i + 1].on : false;

            if (cur.on && !runStart) runStart = { h: cur.h, m: cur.m };
            if (runStart && cur.on && !nextOn) {
                // end exactly at last true instant
                push(runStart, { h: cur.h, m: cur.m });
                runStart = null;
            }
        }
    }

    return out;
}

export default function AvailabilityPage() {
    // ---------- toast state (INSIDE component) ----------
    const [toasts, setToasts] = useState<Toast[]>([]);
    const nextToastId = useMemo(() => ({ v: 1 }), []);

    function showToast(kind: ToastKind, text: string, ms = 2200) {
        const id = nextToastId.v++;
        setToasts((t) => [...t, { id, kind, text }]);
        if (ms > 0) setTimeout(() => removeToast(id), ms);
    }
    function removeToast(id: number) {
        setToasts((t) => t.filter((x) => x.id !== id));
    }

    // ---------- form + data state ----------
    const [form, setForm] = useState<WindowInput>({
        day: 1,
        startHour: 0,
        startMin: 0,
        endHour: 0,
        endMin: 0,
    });
    const [windows, setWindows] = useState<WindowInput[]>([]);
    const [rawSchedule, setRawSchedule] = useState<string>("");
    const [loading, setLoading] = useState(false);
    const [saving, setSaving] = useState(false);
    const [banner, setBanner] = useState<{ kind: "ok" | "err"; text: string } | null>(
        null
    ); // kept for large inline messages if desired

    /** Load schedule from backend and render as windows/table */
    async function loadSchedule() {
        setLoading(true);
        setBanner(null);
        try {
            const res = await fetch(`${API_BASE}/schedule?driverId=${DRIVER_ID}`);
            if (!res.ok) throw new Error(await res.text());
            const data: ScheduleDTO = await res.json();
            setRawSchedule(JSON.stringify(data, null, 2));
            setWindows(scheduleToWindows(data));
        } catch (e: any) {
            setBanner({ kind: "err", text: e?.message ?? "Failed to load schedule" });
            showToast("error", "Failed to load schedule");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => {
        loadSchedule();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    /** Handlers */
    const onChange = (patch: Partial<WindowInput>) =>
        setForm((prev) => ({ ...prev, ...patch }));

    async function addWindow() {
        const v = validate(form);
        if (v) {
            setBanner({ kind: "err", text: v });
            showToast("error", v);
            return;
        }
        setSaving(true);
        setBanner(null);
        try {
            const res = await fetch(
                `${API_BASE}/schedule/timeslots?driverId=${DRIVER_ID}`,
                {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(form),
                }
            );
            if (!res.ok) throw new Error(await res.text());
            setBanner({ kind: "ok", text: "Timeslot saved." });
            showToast("success", "Timeslot saved successfully");

            await loadSchedule();
        } catch (e: any) {
            const msg = e?.message ?? "Save failed";
            setBanner({ kind: "err", text: msg });
            showToast("error", msg);
        } finally {
            setSaving(false);
        }
    }

    async function removeWindow(w: WindowInput) {
        setSaving(true);
        setBanner(null);
        try {
            const res = await fetch(
                `${API_BASE}/schedule/timeslots?driverId=${DRIVER_ID}`,
                {
                    method: "DELETE",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(w),
                }
            );
            if (!res.ok) throw new Error(await res.text());
            setBanner({ kind: "ok", text: "Timeslot removed." });
            showToast("success", "Timeslot removed");
            await loadSchedule();
        } catch (e: any) {
            const msg = e?.message ?? "Remove failed";
            setBanner({ kind: "err", text: msg });
            showToast("error", msg);
        } finally {
            setSaving(false);
        }
    }

    async function clearAll() {
        setSaving(true);
        setBanner(null);
        try {
            const res = await fetch(
                `${API_BASE}/schedule/clear?driverId=${DRIVER_ID}`,
                { method: "DELETE" }
            );
            if (!res.ok) throw new Error(await res.text());
            setBanner({ kind: "ok", text: "All timeslots cleared." });
            showToast("success", "All timeslots cleared");
            await loadSchedule();
        } catch (e: any) {
            const msg = e?.message ?? "Clear failed";
            setBanner({ kind: "err", text: msg });
            showToast("error", msg);
        } finally {
            setSaving(false);
        }
    }

    /** UI */
    return (
        <div style={{ maxWidth: 720, margin: "24px auto", fontFamily: "system-ui, sans-serif" }}>
            <h1>Driver Availability</h1>

            {/* Pretty toasts */}
            <ToastHost toasts={toasts} remove={removeToast} />

            {/* Optional inline banner (kept for larger messages) */}
            {banner && (
                <div
                    role={banner.kind === "err" ? "alert" : "status"}
                    style={{
                        padding: 10,
                        border: "1px solid",
                        marginBottom: 12,
                        background: banner.kind === "err" ? "#fef2f2" : "#ecfdf5",
                        borderColor: banner.kind === "err" ? "#fecaca" : "#bbf7d0",
                        color: banner.kind === "err" ? "#7f1d1d" : "#065f46",
                        borderRadius: 8,
                    }}
                >
                    {banner.text}
                </div>
            )}

            {loading && <div>Loading…</div>}

            {/* ==== FORM ==== */}
            <section
                style={{
                    border: "1px solid #ddd",
                    borderRadius: 8,
                    padding: 16,
                    marginBottom: 16,
                }}
            >
                <h2 style={{ marginTop: 0, fontSize: 18 }}>Add availability window</h2>

                <div
                    style={{
                        display: "grid",
                        gridTemplateColumns: "140px 1fr 120px 1fr",
                        gap: 8,
                        alignItems: "center",
                    }}
                >
                    <label htmlFor="day">Day</label>
                    <select
                        id="day"
                        value={form.day}
                        onChange={(e) => onChange({ day: Number(e.target.value) })}
                        style={{ gridColumn: "2 / span 3" }}
                    >
                        {DAYS.map((d) => (
                            <option key={d.value} value={d.value}>
                                {d.label}
                            </option>
                        ))}
                    </select>

                    <label htmlFor="startHour">Start Hour</label>
                    <select
                        id="startHour"
                        value={form.startHour}
                        onChange={(e) => onChange({ startHour: Number(e.target.value) })}
                    >
                        {HOURS.map((h) => (
                            <option key={h} value={h}>
                                {h}
                            </option>
                        ))}
                    </select>

                    <label htmlFor="startMin">Start Min</label>
                    <select
                        id="startMin"
                        value={form.startMin}
                        onChange={(e) => onChange({ startMin: Number(e.target.value) as 0 | 30 })}
                    >
                        <option value={0}>0</option>
                        <option value={30}>30</option>
                    </select>

                    <label htmlFor="endHour">End Hour</label>
                    <select
                        id="endHour"
                        value={form.endHour}
                        onChange={(e) => onChange({ endHour: Number(e.target.value) })}
                    >
                        {HOURS.map((h) => (
                            <option key={h} value={h}>
                                {h}
                            </option>
                        ))}
                    </select>

                    <label htmlFor="endMin">End Min</label>
                    <select
                        id="endMin"
                        value={form.endMin}
                        onChange={(e) => onChange({ endMin: Number(e.target.value) as 0 | 30 })}
                    >
                        <option value={0}>0</option>
                        <option value={30}>30</option>
                    </select>

                    <div style={{ gridColumn: "1 / -1", marginTop: 8 }}>
                        <button onClick={addWindow} disabled={saving}>
                            {saving ? "Saving…" : "Save window"}
                        </button>
                    </div>
                </div>
            </section>

            {/* ==== WINDOWS TABLE ==== */}
            <section>
                <h2 style={{ fontSize: 18 }}>Current windows</h2>
                {windows.length === 0 ? (
                    <p>No windows configured.</p>
                ) : (
                    <table style={{ width: "100%", borderCollapse: "collapse" }}>
                        <thead>
                        <tr>
                            <th style={{ textAlign: "left", borderBottom: "1px solid #ddd", padding: 6 }}>
                                Day
                            </th>
                            <th style={{ textAlign: "left", borderBottom: "1px solid #ddd", padding: 6 }}>
                                Start
                            </th>
                            <th style={{ textAlign: "left", borderBottom: "1px solid #ddd", padding: 6 }}>
                                End
                            </th>
                            <th style={{ borderBottom: "1px solid #ddd" }} />
                        </tr>
                        </thead>
                        <tbody>
                        {windows.map((w, i) => (
                            <tr key={i}>
                                <td style={{ padding: 6 }}>
                                    {DAYS.find((d) => d.value === w.day)?.label}
                                </td>
                                <td style={{ padding: 6 }}>{toHHMM(w.startHour, w.startMin)}</td>
                                <td style={{ padding: 6 }}>{toHHMM(w.endHour, w.endMin)}</td>
                                <td style={{ padding: 6, textAlign: "right" }}>
                                    <button onClick={() => removeWindow(w)} disabled={saving}>
                                        Remove
                                    </button>
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                )}

                <div style={{ marginTop: 12, display: "flex", gap: 8 }}>
                    <button onClick={clearAll} disabled={saving || windows.length === 0}>
                        Clear all
                    </button>
                    <button onClick={loadSchedule} disabled={saving}>
                        Reload
                    </button>
                </div>
            </section>

            {/* Raw JSON for debugging / demo */}
            <details style={{ marginTop: 16 }}>
                <summary>Raw schedule (from GET)</summary>
                <pre
                    style={{
                        whiteSpace: "pre-wrap",
                        background: "#f8f8f8",
                        padding: 12,
                        border: "1px solid #eee",
                    }}
                >
{rawSchedule || "(empty)"}
        </pre>
            </details>

            <p style={{ marginTop: 16, color: "#666" }}>
                Minutes allowed: 0 or 30. Start time must be before End time.
            </p>
        </div>
    );
}
