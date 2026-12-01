(() => {
    "use strict";

    const SERVER_INCLUDES_WORKING_TIME = true;

    const MAX_WEEKLY_MINUTES = 52 * 60;
    const DAYS = ["일", "월", "화", "수", "목", "금", "토"];

    document.addEventListener("DOMContentLoaded", () => {
        const dropdownEl = document.getElementById("userDropDown");
        if (!dropdownEl) return; // 비로그인 상태

        const $ = (id) => document.getElementById(id);
        const clockInBtn = $("clock-in-btn");
        const clockOutBtn = $("clock-out-btn");

        const state = { today: null, weeklyMinutes: 0, loaded: false, submitting: false };

        // ---------- 공통 요청 함수 ----------
        async function request(url, options = {}) {
            const method = options.method || "GET";
            const headers = { Accept: "application/json" };

            if (method !== "GET") {
                const token = document.querySelector('meta[name="_csrf"]')?.content;
                const headerName = document.querySelector('meta[name="_csrf_header"]')?.content;
                if (token && headerName) headers[headerName] = token;
            }

            const base = document.querySelector('meta[name="context-path"]')?.content || "/";
            const response = await fetch(base.replace(/\/$/, "") + url, { method, headers });

            const isJson = (response.headers.get("content-type") || "").includes("json");

            // 세션 만료: 401 이거나, 로그인 페이지(HTML)로 리다이렉트된 경우
            if (response.status === 401 || (response.redirected && !isJson)) {
                throw new Error("로그인이 만료되었습니다. 다시 로그인해 주세요.");
            }

            const body = isJson ? await response.json() : null;

            if (!response.ok || !isJson) {
                throw new Error(body?.message || `요청에 실패했습니다. (${response.status})`);
            }
            return body;
        }

        // ---------- 화면 그리기 ----------
        function toDate(value) {
            return value ? new Date(value) : null; // "2026-12-01T09:00:00"
        }

        function formatTime(value) {
            return value ? value.substring(11, 16) : "미등록";
        }

        function renderButtons() {
            const clockedIn = Boolean(state.today?.clockInTime);
            const clockedOut = Boolean(state.today?.clockOutTime);
            const blocked = !state.loaded || state.submitting;

            clockInBtn.disabled = blocked || clockedIn;
            clockOutBtn.disabled = blocked || !clockedIn || clockedOut;
        }

        function renderToday() {
            $("clock-in-time").textContent = formatTime(state.today?.clockInTime);
            $("clock-out-time").textContent = formatTime(state.today?.clockOutTime);
        }

        function renderWeekly() {
            const minutes = state.weeklyMinutes;

            const percent = Math.min(
                100,
                (minutes / MAX_WEEKLY_MINUTES) * 100
            );

            $("weekly-time-display").textContent =
                `${Math.floor(minutes / 60)}h ${minutes % 60}m`;

            $("weekly-progress-bar").style.width = `${percent}%`;

            $("weekly-progress-bar").setAttribute(
                "aria-valuenow",
                Math.round(percent)
            );
        }

        function renderClock() {
            const now = new Date();
            const pad = (n) => String(n).padStart(2, "0");
            $("current-work-date").textContent =
                `${now.getFullYear()}년 ${now.getMonth() + 1}월 ${now.getDate()}일 (${DAYS[now.getDay()]}) ` +
                `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
        }

        // ---------- 조회 / 처리 ----------

        async function loadWeekly() {
            const weekly = await request("/api/attendance/weekly");

            state.weeklyMinutes = weekly.weeklyTotalMinutes;

            renderWeekly();
        }

        // 최초 조회
        async function loadAttendance() {
            const [today, weekly] = await Promise.all([
                request("/api/attendance/today"),
                request("/api/attendance/weekly")
            ]);

            state.today = today;
            state.weeklyMinutes = weekly.weeklyTotalMinutes;
            state.loaded = true;

            renderToday();
            renderWeekly();
            renderButtons();
        }

        async function refresh() {
            try {
                await loadAttendance();
            } catch (error) {
                console.error("근태 조회 실패:", error);
            }
        }

        async function refreshWeekly() {
            try {
                await loadWeekly();
            } catch (error) {
                console.error("주간 근무 시간 갱신 실패:", error);
            }
        }

        async function submitAttendance(url, confirmMessage) {
            if (state.submitting || !confirm(confirmMessage)) return;

            state.submitting = true; // 중복 클릭 방지
            renderButtons();

            try {
                const result = await request(url, { method: "POST" });
                alert(result.message);
            } catch (error) {
                alert(error.message);
            } finally {
                await refresh(); // 실패해도 서버의 최신 상태로 맞춤
                state.submitting = false;
                renderButtons();
            }
        }

        clockInBtn.addEventListener("click", () =>
            submitAttendance("/api/attendance/clock-in", "출근 처리하시겠습니까?"));
        clockOutBtn.addEventListener("click", () =>
            submitAttendance("/api/attendance/clock-out", "퇴근 처리하시겠습니까?"));

        // ---------- 드롭다운 hover ----------
        const toggleEl = dropdownEl.querySelector(".dropdown-toggle");
        const dropdown = bootstrap.Dropdown.getOrCreateInstance(toggleEl);
        let closeTimer;

        dropdownEl.addEventListener("mouseenter", () => {
            clearTimeout(closeTimer);
            dropdown.show();
            refresh();
        });

        dropdownEl.addEventListener("mouseleave", () => {
            closeTimer = setTimeout(() => {
                // select 옵션창이 열려 있을 때는 닫지 않음
                if (document.activeElement.tagName !== "SELECT") dropdown.hide();
            }, 200);
        });

        renderClock();
        setInterval(renderClock, 1000);
        // 주간 누적 근무 시간은 1분마다 서버에서 다시 조회
        setInterval(refreshWeekly, 60_000);
        refresh();
    });
})();