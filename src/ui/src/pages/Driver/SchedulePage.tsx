import React, { useEffect, useMemo, useRef, useState } from "react";
import DriverTopBar from "./DriverTopbar";
import { fetchWithRefresh } from "../../Auth";

/**
 * Config
 */
const API_BASE =
    process.env.REACT_APP_API_BASE_URL ??
    "http://localhost:8080/react_example_api_war_exploded";
const DRIVER_ID = 1;

/** Backend DTO: day -> hour -> {0,30} */
type HalfHourFlags = { 0: boolean; 30: boolean };
type DayHours = Record<string, HalfHourFlags>; // "0".."23"
type ScheduleDTO = Record<string, DayHours>;   // "1".."7"

/** Window (endBlock is inclusive) */
type WindowBlock = {
    day: number;
    startHour: number;
    startBlockMin: 0 | 30;
    endBlockHour: number;
    endBlockMin: 0 | 30;
};

/** Grid tuning */
const ROW_HEIGHT = 16;
const BORDER_COLOR = "#e5e7eb"; // slate-200
const HOUR_LINE = "#cbd5e1";    // slate-300
const OFF_BG = "#fff";
const ON_BG = "#a7f3d0";        // emerald-200
const ON_STROKE = "#059669";    // emerald-600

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
                bottom: 24,
                left: "50%",
                transform: "translateX(-50%)",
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
                        minWidth: 420,
                        maxWidth: 640,
                        padding: "12px 14px",
                        borderRadius: 10,
                        boxShadow: "0 8px 24px rgba(0,0,0,0.2)",
                        color: t.kind === "success" ? "#064e3b" : "#991b1b",
                        background:
                            t.kind === "success"
                                ? "linear-gradient(0deg,#d1fae5,#ecfdf5)"
                                : "linear-gradient(0deg,#fee2e2,#fef2f2)",
                        border: `1px solid ${t.kind === "success" ? "#34d399" : "#f87171"}`,
                    }}
                >
                    <div style={{ fontWeight: 700, marginBottom: 6, color: t.kind === "success" ? "#065f46" : "#7f1d1d" }}>
                        {t.kind === "success" ? "Success" : "Error"}
                    </div>
                    <div>{t.text}</div>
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

/** Labels */
const DAYS = [
    { label: "Mon", value: 1 },
    { label: "Tue", value: 2 },
    { label: "Wed", value: 3 },
    { label: "Thu", value: 4 },
    { label: "Fri", value: 5 },
    { label: "Sat", value: 6 },
    { label: "Sun", value: 7 },
];
const DAY_FULL: Record<number, string> = {
    1: "Monday", 2: "Tuesday", 3: "Wednesday", 4: "Thursday", 5: "Friday", 6: "Saturday", 7: "Sunday"
};

const pad = (n: number) => (n < 10 ? `0${n}` : `${n}`);
const toHHMM = (h: number, m: number) => `${pad(h)}:${pad(m)}`;

/** 48 half-hours */
const SLOTS = Array.from({ length: 48 }, (_, i) => {
    const h = Math.floor(i / 2);
    const m = (i % 2 ? 30 : 0) as 0 | 30;
    return { h, m, label: `${pad(h)}:${m === 0 ? "00" : "30"}` };
});
const toIndex = (h: number, m: 0 | 30) => h * 2 + (m === 30 ? 1 : 0);

/** Display helper: inclusive block -> exclusive end string (+30min) */
function toDisplayEnd(h: number, m: 0 | 30) {
    let hh = h, mm: 0 | 30 = m;
    if (mm === 0) mm = 30; else { mm = 0; hh += 1; }
    return hh === 24 && mm === 0 ? "24:00" : toHHMM(hh, mm);
}

/** Convert DTO -> windows (runs of true, end block inclusive) */
function scheduleToWindows(s: ScheduleDTO): WindowBlock[] {
    const out: WindowBlock[] = [];
    for (let day = 1; day <= 7; day++) {
        const hours = s?.[String(day)];
        if (!hours) continue;
        const flags: boolean[] = SLOTS.map(({ h, m }) => !!hours?.[String(h)]?.[m]);
        let runStart: number | null = null;
        flags.forEach((on, idx) => {
            const nextOn = idx < flags.length - 1 ? flags[idx + 1] : false;
            if (on && runStart === null) runStart = idx;
            if (runStart !== null && on && !nextOn) {
                const sIdx = runStart, eIdx = idx;
                const sH = Math.floor(sIdx / 2), sM = (sIdx % 2 ? 30 : 0) as 0 | 30;
                const eH = Math.floor(eIdx / 2), eM = (eIdx % 2 ? 30 : 0) as 0 | 30;
                out.push({ day, startHour: sH, startBlockMin: sM, endBlockHour: eH, endBlockMin: eM });
                runStart = null;
            }
        });
    }
    return out;
}

/** Empty schedule */
function emptySchedule(): ScheduleDTO {
    const baseHour: HalfHourFlags = { 0: false, 30: false };
    const hours: DayHours = Object.fromEntries(
        Array.from({ length: 24 }, (_, h) => [String(h), { ...baseHour }])
    );
    return Object.fromEntries(
        Array.from({ length: 7 }, (_, i) => [String(i + 1), JSON.parse(JSON.stringify(hours))])
    );
}

/** Server payload key mapping (inclusive end) */
const toServerPayload = (w: WindowBlock) => ({
    day: w.day,
    startHour: w.startHour,
    startMin: w.startBlockMin,
    endHour: w.endBlockHour,
    endMin: w.endBlockMin,
});

export default function SchedulePage() {
    /** Toasts */
    const [toasts, setToasts] = useState<Toast[]>([]);
    const nextToastId = useMemo(() => ({ v: 1 }), []);
    const showToast = (kind: ToastKind, text: string, ms = 2200) => {
        const id = nextToastId.v++;
        setToasts((t) => [...t, { id, kind, text }]);
        if (ms > 0) setTimeout(() => removeToast(id), ms);
    };
    const removeToast = (id: number) => setToasts((t) => t.filter((x) => x.id !== id));

    /** State */
    const [schedule, setSchedule] = useState<ScheduleDTO>(emptySchedule());
    const [rawSchedule, setRawSchedule] = useState<string>("");
    const [loading, setLoading] = useState(false);
    const [saving, setSaving] = useState(false);
    const [dirty, setDirty] = useState(false);

    /** Load from backend */
    async function loadSchedule() {
        setLoading(true);
        try {
            const res = await fetchWithRefresh(`${API_BASE}/driver/schedule?driverId=${DRIVER_ID}`);
            if (!res.ok) throw new Error(await res.text());
            const data: ScheduleDTO = await res.json();
            setRawSchedule(JSON.stringify(data, null, 2));
            setSchedule(() => {
                const base = emptySchedule();
                for (let d = 1; d <= 7; d++) {
                    const day = data[String(d)];
                    if (!day) continue;
                    for (let h = 0; h <= 23; h++) {
                        const f = day[String(h)];
                        base[String(d)][String(h)] = {
                            0: !!f?.[0],
                            30: !!f?.[30],
                        };
                    }
                }
                return base;
            });
            setDirty(false);
            
            // Add a short delay to ensure user interactions are fully processed
            await new Promise(resolve => setTimeout(resolve, 1500));
        } catch (e: any) {
            showToast("error", e?.message ?? "Failed to load schedule");
        } finally {
            setLoading(false);
        }
    }

    useEffect(() => { loadSchedule(); /* eslint-disable-next-line */ }, []);

    /** Drag-to-paint */
    const draggingRef = useRef(false);
    const paintValueRef = useRef<boolean>(false);

    const onCellPointerDown = (e: React.PointerEvent, day: number, h: number, m: 0 | 30) => {
        e.preventDefault();
        
        // Prevent interaction during loading
        if (loading) return;
        
        const current = schedule[String(day)][String(h)][m];
        draggingRef.current = true;
        paintValueRef.current = !current;
        setSchedule((prev) => {
            const next = structuredClone(prev);
            (next[String(day)][String(h)][m] as boolean) = !current;
            return next;
        });
        setDirty(true);
    };
    const onCellPointerEnter = (_e: React.PointerEvent, day: number, h: number, m: 0 | 30) => {
        if (!draggingRef.current || loading) return;
        const value = paintValueRef.current;
        setSchedule((prev) => {
            const next = structuredClone(prev);
            (next[String(day)][String(h)][m] as boolean) = value;
            return next;
        });
        setDirty(true);
    };
    const onPointerUpAnywhere = () => (draggingRef.current = false);

    useEffect(() => {
        const up = () => (draggingRef.current = false);
        window.addEventListener("pointerup", up);
        window.addEventListener("pointercancel", up);
        return () => {
            window.removeEventListener("pointerup", up);
            window.removeEventListener("pointercancel", up);
        };
    }, []);

    /** Persist helpers */
    async function saveGrid() {
        setSaving(true);
        try {
            const windows = scheduleToWindows(schedule);
            const clearRes = await fetchWithRefresh(`${API_BASE}/driver/schedule/clear?driverId=${DRIVER_ID}`, { method: "DELETE" });
            if (!clearRes.ok) throw new Error(await clearRes.text());

            for (const w of windows) {
                const res = await fetchWithRefresh(`${API_BASE}/driver/schedule/timeslots?driverId=${DRIVER_ID}`, {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(toServerPayload(w)),
                });
                if (!res.ok) throw new Error(await res.text());
            }
            showToast("success", "Availability saved");
            setDirty(false);
            await loadSchedule(); // refresh from source of truth
        } catch (e: any) {
            showToast("error", e?.message ?? "Save failed");
        } finally {
            setSaving(false);
        }
    }

    async function clearAll() {
        // local clear only; still needs Save to persist
        setSchedule(emptySchedule());
        setRawSchedule("{}");
        setDirty(true);
        showToast("success", "Cleared all schedule. Click Save to persist. ", 2500);
    }

    /** Warn on leave if dirty */
    useEffect(() => {
        const handler = (e: BeforeUnloadEvent) => {
            if (!dirty) return;
            e.preventDefault();
            e.returnValue = "";
        };
        window.addEventListener("beforeunload", handler);
        return () => window.removeEventListener("beforeunload", handler);
    }, [dirty]);

    /** Windows for table view */
    const windows = useMemo(() => scheduleToWindows(schedule), [schedule]);

    return (
        <div>
            <DriverTopBar />
            <div
                style={{
                    maxWidth: 960,
                    margin: "24px auto",
                    fontFamily: "system-ui, sans-serif",
                    userSelect: "none",
                }}
                onPointerUp={onPointerUpAnywhere}
                onPointerCancel={onPointerUpAnywhere}
            >
                <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                    <h1 style={{ margin: 0 }}>Driver Availability</h1>
                    {dirty && (
                        <span
                            aria-live="polite"
                            style={{
                                fontSize: 12,
                                padding: "2px 8px",
                                borderRadius: 999,
                                background: "#fff7ed",
                                color: "#9a3412",
                                border: "1px solid #fdba74",
                            }}
                        >
                Unsaved changes
            </span>
                    )}
                </div>

                <ToastHost toasts={toasts} remove={removeToast} />

                {loading && (
                    <div style={{ 
                        marginTop: 8, 
                        textAlign: "center", 
                        color: "#6b7280",
                        fontSize: "14px",
                        fontWeight: 500
                    }}>
                        Loading schedule... Please wait
                    </div>
                )}

                {/* ==== GRID SECTION ==== */}
                <section
                    style={{
                        border: "2px solid #ddd",
                        borderRadius: 8,
                        padding: 16,
                        marginTop: 12,
                        marginBottom: 20,
                    }}
                >
                    <h2 style={{ marginTop: 0, fontSize: 18 }}>Edit Weekly Availability</h2>
                    <p style={{ marginTop: 0, color: "#666" }}>
                        Click or drag to toggle 30‑minute blocks. Changes are local until you press <strong>Save</strong>.
                    </p>

                    <div style={{ display: "flex", gap: 16, alignItems: "center", marginBottom: 8 }}>
            <span style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
                <span style={{ width: 14, height: 14, background: ON_BG, boxShadow: `inset 0 0 0 2px ${ON_STROKE}`, borderRadius: 2 }} />
                <span style={{ color: "#334155", fontSize: 12 }}>Available</span>
            </span>
                        <span style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
                <span style={{ width: 14, height: 14, background: OFF_BG, boxShadow: `inset 0 0 0 1px ${BORDER_COLOR}`, borderRadius: 2 }} />
                <span style={{ color: "#334155", fontSize: 12 }}>Unavailable</span>
            </span>
                    </div>

                    {/* Grid */}
                    <div
                        style={{
                            display: "grid",
                            gridTemplateColumns: "72px repeat(7, 1fr)",
                            gap: 0,
                            borderTop: `1px solid ${BORDER_COLOR}`,
                            borderLeft: `1px solid ${BORDER_COLOR}`,
                            opacity: loading ? 0.4 : 1,
                            filter: loading ? "grayscale(100%)" : "none",
                            transition: "opacity 0.3s ease, filter 0.3s ease",
                        }}
                    >
                        {/* Header row */}
                        <div style={{ borderRight: `1px solid ${BORDER_COLOR}`, padding: "6px 8px" }} />
                        {DAYS.map((d) => (
                            <div
                                key={d.value}
                                style={{
                                    textAlign: "center",
                                    fontWeight: 700,
                                    padding: "8px 0",
                                    borderRight: `1px solid ${BORDER_COLOR}`,
                                    background: loading ? "#e5e7eb" : "#f1f5f9",
                                    color: loading ? "#9ca3af" : "#1f2937",
                                    transition: "background 0.3s ease, color 0.3s ease",
                                }}
                            >
                                {d.label}
                            </div>
                        ))}

                        {/* Rows: 48 half-hours */}
                        {SLOTS.map(({ h, m, label }, rowIdx) => (
                            <React.Fragment key={rowIdx}>
                                {/* time label */}
                                <div
                                    onPointerDown={(e) => e.preventDefault()}
                                    style={{
                                        position: "sticky",
                                        left: 0,
                                        zIndex: 1,
                                        fontSize: 12,
                                        color: loading ? "#9ca3af" : "#475569",
                                        padding: "0 8px",
                                        lineHeight: `${ROW_HEIGHT}px`,
                                        height: ROW_HEIGHT,
                                        borderRight: `1px solid ${BORDER_COLOR}`,
                                        borderBottom: m === 30
                                            ? `1px dashed ${BORDER_COLOR}`
                                            : `1px solid ${HOUR_LINE}`,
                                        background: loading ? "#f3f4f6" : "#f8fafc",
                                        display: "flex",
                                        alignItems: "center",
                                        justifyContent: "flex-end",
                                        transition: "color 0.3s ease, background 0.3s ease",
                                    }}
                                >
                                    {label}
                                </div>

                                {/* seven day cells */}
                                {DAYS.map((d) => {
                                    const on = schedule[String(d.value)][String(h)][m];
                                    return (
                                        <div
                                            key={`${d.value}-${h}-${m}`}
                                            onPointerDown={(e) => onCellPointerDown(e, d.value, h, m)}
                                            onPointerEnter={(e) => onCellPointerEnter(e, d.value, h, m)}
                                            style={{
                                                height: ROW_HEIGHT,
                                                borderRight: `1px solid ${BORDER_COLOR}`,
                                                borderBottom: m === 30 ? `1px dashed ${BORDER_COLOR}` : `1px solid ${HOUR_LINE}`,
                                                background: on ? ON_BG : OFF_BG,
                                                boxShadow: on ? `inset 0 0 0 2px ${ON_STROKE}` : `inset 0 0 0 1px ${BORDER_COLOR}`,
                                                cursor: loading ? "not-allowed" : "pointer",
                                                touchAction: "none",
                                                transition: "background 60ms, box-shadow 60ms",
                                                pointerEvents: loading ? "none" : "auto",
                                            }}
                                            title={loading ? "Loading..." : `${DAY_FULL[d.value]} ${label}`}
                                        />
                                    );
                                })}
                            </React.Fragment>
                        ))}
                    </div>

                    {/* Actions */}
                    <div style={{ marginTop: 12, display: "flex", gap: 10 }}>
                        <button onClick={saveGrid} disabled={!dirty || saving}>
                            {saving ? "Saving…" : "Save"}
                        </button>
                        <button
                            onClick={() => {
                                if (window.confirm("Are you sure you want to clear all the available schedule?")) {
                                    clearAll();
                                }
                            }}
                            disabled={saving}
                        >
                            Clear All
                        </button>
                        <button onClick={loadSchedule} disabled={saving}>
                            Reload from server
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
                    <h2 style={{ fontSize: 18 }}>Preview of Availability (Unsaved until you click Save)</h2>
                    {windows.length === 0 ? (
                        <p>No windows configured.</p>
                    ) : (
                        <table style={{ width: "100%", borderCollapse: "collapse" }}>
                            <thead>
                            <tr>
                                <th style={{ textAlign: "left", borderBottom: "1px solid #ddd", padding: 6 }}>Day</th>
                                <th style={{ textAlign: "left", borderBottom: "1px solid #ddd", padding: 6 }}>Start</th>
                                <th style={{ textAlign: "left", borderBottom: "1px solid #ddd", padding: 6 }}>End</th>
                            </tr>
                            </thead>
                            <tbody>
                            {windows.map((w, i) => (
                                <tr key={i}>
                                    <td style={{ padding: 6 }}>{DAY_FULL[w.day]}</td>
                                    <td style={{ padding: 6 }}>{toHHMM(w.startHour, w.startBlockMin)}</td>
                                    <td style={{ padding: 6 }}>{toDisplayEnd(w.endBlockHour, w.endBlockMin)}</td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    )}
                </section>

    {/*            /!* Debug JSON *!/*/}
    {/*            <details style={{ marginTop: 16 }}>*/}
    {/*                <summary>Raw schedule (For Debugging)</summary>*/}
    {/*                <pre*/}
    {/*                    style={{*/}
    {/*                        whiteSpace: "pre-wrap",*/}
    {/*                        background: "#f8f8f8",*/}
    {/*                        padding: 12,*/}
    {/*                        border: "1px solid #eee",*/}
    {/*                    }}*/}
    {/*                >*/}
    {/*{rawSchedule || "(empty)"}*/}
    {/*        </pre>*/}
    {/*            </details>*/}

                {/*<div style={{ marginTop: 16, color: "#666" }}>*/}
                {/*    <p>1. Minutes allowed: 0 or 30.</p>*/}
                {/*    <p>2. End block is inclusive (equality = one 30‑min slot).</p>*/}
                {/*</div>*/}
            </div>
        </div>
    );
}
