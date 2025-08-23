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

/** UI model for a window (uses INCLUSIVE END BLOCK semantics) */
type WindowBlockInput = {
    day: number;                // 1..7
    startHour: number;          // 0..23
    startBlockMin: 0 | 30;      // block start minute
    endBlockHour: number;       // 0..23
    endBlockMin: 0 | 30;        // INCLUSIVE last 30-min block
};

/** Toasts */
type ToastKind = "success" | "error";
type Toast = { id: number; kind: ToastKind; text: string };

function ToastHost({ toasts, remove }: { toasts: Toast[]; remove: (id: number) => void }) {
    return (
        <div
            aria-live="polite"
            aria-atomic="true"
            style={{
                position: "fixed",
                bottom: 50,
                right: 600,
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
                        minWidth: 450,
                        maxWidth: 600,
                        padding: "12px 14px",
                        borderRadius: 10,
                        boxShadow: "0 8px 24px rgba(0,0,0,0.2)",
                        color: "#0b2e13",
                        background:
                            t.kind === "success"
                                ? "linear-gradient(0deg,#d1fae5,#ecfdf5)"
                                : "linear-gradient(0deg,#fee2e2,#fef2f2)",
                        border: `1px solid ${t.kind === "success" ? "#34d399" : "#f87171"}`,
                    }}
                >
                    <div style={{ fontWeight: 700, marginBottom: 8, color: t.kind === "success" ? "#065f46" : "#7f1d1d" }}>
                        {t.kind === "success" ? "Success" : "Error"}
                    </div>
                    <div style={{ color: t.kind === "success" ? "#064e3b" : "#991b1b" }}>{t.text}</div>
                    <button
                        onClick={() => remove(t.id)}
                        aria-label="Dismiss"
                        style={{
                            marginTop: 12,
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

/** Day labels */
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

/** Display helper: convert an INCLUSIVE end block to an exclusive human end time (+30 mins) */
function toHHMMDisplayEnd(endBlockHour: number, endBlockMin: 0 | 30) {
    let h = endBlockHour;
    let m: 0 | 30 = endBlockMin;
    if (m === 0) {
        m = 30;
    } else {
        m = 0;
        h = h + 1;
    }
    if (h === 24 && m === 0) return "24:00"; // display only; model stays 0..23
    return toHHMM(h, m);
}

/** Validate (inclusive end BLOCK): allow equality for single 30-min slot */
function validate(w: WindowBlockInput): string | null {
    if (w.day < 1 || w.day > 7) return "Day must be 1–7.";
    if (w.startHour < 0 || w.startHour > 23 || w.endBlockHour < 0 || w.endBlockHour > 23)
        return "Hour must be 0–23.";
    if (!([0, 30] as const).includes(w.startBlockMin) || !([0, 30] as const).includes(w.endBlockMin))
        return "Minute must be 0 or 30.";

    const s = w.startHour * 60 + w.startBlockMin;     // inclusive start block
    const e = w.endBlockHour * 60 + w.endBlockMin;    // inclusive end block

    if (s > e) return "Start block must be ≤ end block.";
    // NOTE: equality is valid (exactly one 30-min slot). Do NOT reject s === e.
    return null;
}

/** Convert GET /schedule to windows using inclusive end: [start, last_true] (BLOCKS) */
function scheduleToWindows(s: ScheduleDTO): WindowBlockInput[] {
    const out: WindowBlockInput[] = [];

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
                startBlockMin: start.m,
                endBlockHour: end.h,
                endBlockMin: end.m,
            });
        };

        for (let i = 0; i < steps.length; i++) {
            const cur = steps[i];
            const isLast = i === steps.length - 1;
            const nextOn = !isLast ? steps[i + 1].on : false;

            if (cur.on && !runStart) runStart = { h: cur.h, m: cur.m };
            if (runStart && cur.on && !nextOn) {
                push(runStart, { h: cur.h, m: cur.m }); // end at last true instant (inclusive block)
                runStart = null;
            }
        }
    }

    return out;
}

/** Map UI model (blocks) -> server payload keys (keep inclusive end as-is) */
function toServerPayload(w: WindowBlockInput) {
    return {
        day: w.day,
        startHour: w.startHour,
        startMin: w.startBlockMin,
        endHour: w.endBlockHour,
        endMin: w.endBlockMin, // inclusive end block (backend already supports start==end)
    };
}

export default function AvailabilityPage() {
    /** Toasts only (no duplicate banner) */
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

    const [form, setForm] = useState<WindowBlockInput>({
        day: 1,
        startHour: 0,
        startBlockMin: 0,
        endBlockHour: 0,
        endBlockMin: 0,
    });
    const [windows, setWindows] = useState<WindowBlockInput[]>([]);
    const [rawSchedule, setRawSchedule] = useState<string>("");
    const [loading, setLoading] = useState(false);
    const [saving, setSaving] = useState(false);

    async function loadSchedule() {
        setLoading(true);
        try {
            const res = await fetch(`${API_BASE}/schedule?driverId=${DRIVER_ID}`);
            if (!res.ok) throw new Error(await res.text());
            const data: ScheduleDTO = await res.json();
            setRawSchedule(JSON.stringify(data, null, 2));
            setWindows(scheduleToWindows(data));
        } catch (e: any) {
            showToast("error", e?.message ?? "Failed to load schedule");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => {
        loadSchedule();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    const onChange = (patch: Partial<WindowBlockInput>) =>
        setForm((prev) => ({ ...prev, ...patch }));

    async function addWindow() {
        const v = validate(form);
        if (v) {
            showToast("error", v);
            return;
        }
        setSaving(true);
        try {
            const res = await fetch(
                `${API_BASE}/schedule/timeslots?driverId=${DRIVER_ID}`,
                {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(toServerPayload(form)),
                }
            );
            if (!res.ok) throw new Error(await res.text());
            showToast("success", "Timeslot saved");
            await loadSchedule();
        } catch (e: any) {
            showToast("error", e?.message ?? "Save failed");
        } finally {
            setSaving(false);
        }
    }

    async function removeWindow(w: WindowBlockInput) {
        setSaving(true);
        try {
            const res = await fetch(
                `${API_BASE}/schedule/timeslots?driverId=${DRIVER_ID}`,
                {
                    method: "DELETE",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(toServerPayload(w)),
                }
            );
            if (!res.ok) throw new Error(await res.text());
            showToast("success", "Timeslot removed");
            await loadSchedule();
        } catch (e: any) {
            showToast("error", e?.message ?? "Remove failed");
        } finally {
            setSaving(false);
        }
    }

    async function clearAll() {
        setSaving(true);
        try {
            const res = await fetch(
                `${API_BASE}/schedule/clear?driverId=${DRIVER_ID}`,
                { method: "DELETE" }
            );
            if (!res.ok) throw new Error(await res.text());
            showToast("success", "All timeslots cleared");
            await loadSchedule();
        } catch (e: any) {
            showToast("error", e?.message ?? "Clear failed");
        } finally {
            setSaving(false);
        }
    }

    return (
        <div style={{ maxWidth: 720, margin: "24px auto", fontFamily: "system-ui, sans-serif" }}>
            <h1>Driver Availability</h1>

            {/* Toasts at bottom (custom coordinates kept as provided) */}
            <ToastHost toasts={toasts} remove={removeToast} />

            {loading && <div>Loading…</div>}

            {/* ==== FORM ==== */}
            <section
                style={{
                    border: "2px solid #ddd",
                    borderRadius: 8,
                    padding: 16,
                    marginBottom: 20,
                }}
            >
                <h2 style={{ marginTop: 0, fontSize: 18 }}>Add Availability Window</h2>

                {/* Day row */}
                <div style={{ display: "grid", gridTemplateColumns: "120px 1fr", gap: 10, marginBottom: 12 }}>
                    <label htmlFor="day" style={{ alignSelf: "center" }}>Day</label>
                    <select
                        id="day"
                        value={form.day}
                        onChange={(e) => onChange({ day: Number(e.target.value) })}
                        style={{ maxWidth: 220 }}
                    >
                        {DAYS.map((d) => (
                            <option key={d.value} value={d.value}>
                                {d.label}
                            </option>
                        ))}
                    </select>
                </div>

                {/* Start / End groups side-by-side */}
                <div
                    style={{
                        display: "grid",
                        gridTemplateColumns: "1fr 1fr",
                        gap: 16,
                        alignItems: "start",
                    }}
                >
                    {/* START group */}
                    <fieldset
                        style={{
                            border: "1px solid #e5e7eb",
                            borderRadius: 8,
                            padding: 12,
                            minWidth: 0,
                        }}
                    >
                        <legend style={{ padding: "0 6px", fontWeight: 600 }}>Start</legend>

                        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 10 }}>
                            <div>
                                <label htmlFor="startHour" style={{ display: "block", fontSize: 12, color: "#555" }}>
                                    Hour
                                </label>
                                <select
                                    id="startHour"
                                    value={form.startHour}
                                    onChange={(e) => onChange({ startHour: Number(e.target.value) })}
                                    style={{ width: "100%" }}
                                >
                                    {HOURS.map((h) => (
                                        <option key={h} value={h}>{h}</option>
                                    ))}
                                </select>
                            </div>

                            <div>
                                <label htmlFor="startBlockMin" style={{ display: "block", fontSize: 12, color: "#555" }}>
                                    Block
                                </label>
                                <select
                                    id="startBlockMin"
                                    value={form.startBlockMin}
                                    onChange={(e) => onChange({ startBlockMin: Number(e.target.value) as 0 | 30 })}
                                    style={{ width: "100%" }}
                                >
                                    <option value={0}>00–29</option>
                                    <option value={30}>30–59</option>
                                </select>
                            </div>
                        </div>
                    </fieldset>

                    {/* END group */}
                    <fieldset
                        style={{
                            border: "1px solid #e5e7eb",
                            borderRadius: 8,
                            padding: 12,
                            minWidth: 0,
                        }}
                    >
                        <legend style={{ padding: "0 6px", fontWeight: 600 }}>End</legend>

                        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 10 }}>
                            <div>
                                <label htmlFor="endBlockHour" style={{ display: "block", fontSize: 12, color: "#555" }}>
                                    Hour
                                </label>
                                <select
                                    id="endBlockHour"
                                    value={form.endBlockHour}
                                    onChange={(e) => onChange({ endBlockHour: Number(e.target.value) })}
                                    style={{ width: "100%" }}
                                >
                                    {HOURS.map((h) => (
                                        <option key={h} value={h}>{h}</option>
                                    ))}
                                </select>
                            </div>

                            <div>
                                <label htmlFor="endBlockMin" style={{ display: "block", fontSize: 12, color: "#555" }}>
                                    Block (inclusive)
                                </label>
                                <select
                                    id="endBlockMin"
                                    value={form.endBlockMin}
                                    onChange={(e) => onChange({ endBlockMin: Number(e.target.value) as 0 | 30 })}
                                    style={{ width: "100%" }}
                                >
                                    <option value={0}>00–29</option>
                                    <option value={30}>30–59</option>
                                </select>
                            </div>
                        </div>
                    </fieldset>
                </div>

                {/* Save button */}
                <div style={{ marginTop: 12 }}>
                    <button onClick={addWindow} disabled={saving}>
                        {saving ? "Saving…" : "Save window"}
                    </button>
                </div>
            </section>

            {/* ==== WINDOWS TABLE ==== */}
            <section
                style={{
                    border: "2px solid #ddd",
                    borderRadius: 8,
                    padding: 12,
                    marginBottom: 12,
                }}
            >
                <h2 style={{ fontSize: 18 }}>Current Windows</h2>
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
                                <td style={{ padding: 6 }}>{toHHMM(w.startHour, w.startBlockMin)}</td>
                                <td style={{ padding: 6 }}>{toHHMMDisplayEnd(w.endBlockHour, w.endBlockMin)}</td>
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

                <div style={{ marginTop: 14, display: "flex", gap: 10 }}>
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
                <summary>Raw schedule (For Debugging)</summary>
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

            <div style={{ marginTop: 16, color: "#666" }}>
                <p>1. Minutes allowed: 0 or 30.</p>
                <p>2. Start block must be ≤ end block. (End block is inclusive; equality = one 30‑min slot.)</p>
            </div>
        </div>
    );
}
