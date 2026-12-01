
document.addEventListener("DOMContentLoaded", () => {

    const API_URL = "/api/attendance";
    const PAGE_SIZE = 20;

    const filterForm = document.getElementById("filter-form");
    const fromInput = document.getElementById("from");
    const toInput = document.getElementById("to");
    const resetButton = document.getElementById("reset-button");

    const attendanceRows = document.getElementById("attendance-rows");
    const pagination = document.getElementById("pagination");
    const errorMessage = document.getElementById("error-message");


    // 오늘 날짜 반환
    function getToday() {
        const now = new Date();

        const year = now.getFullYear();
        const month = String(now.getMonth() + 1).padStart(2, "0");
        const day = String(now.getDate()).padStart(2, "0");

        return `${year}-${month}-${day}`;
    }


    // 오류 메시지 출력
    function showError(message) {
        errorMessage.textContent = message;
        errorMessage.classList.remove("d-none");
    }


    // 오류 메시지 초기화
    function clearError() {
        errorMessage.textContent = "";
        errorMessage.classList.add("d-none");
    }


    // 테이블 메시지 출력
    function showTableMessage(message) {
        attendanceRows.replaceChildren();

        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = 5;
        cell.className = "text-center py-4";
        cell.textContent = message;

        row.appendChild(cell);
        attendanceRows.appendChild(row);
    }


    // 날짜 포맷
    function formatWorkDate(dateString) {
        if (!dateString) return "-";

        const [year, month, day] = dateString.split("-").map(Number);
        const date = new Date(year, month - 1, day);

        const weekdays = ["일", "월", "화", "수", "목", "금", "토"];

        return `${dateString} (${weekdays[date.getDay()]})`;
    }


    // 시간 포맷
    function formatTime(dateTimeString) {
        if (!dateTimeString) return "-";

        const timePart = dateTimeString.includes("T")
            ? dateTimeString.split("T")[1]
            : dateTimeString.split(" ")[1];

        return timePart ? timePart.slice(0, 5) : "-";
    }


    // 일반 셀 생성
    function createCell(text, className = "min-width") {
        const cell = document.createElement("td");
        cell.className = className;

        const paragraph = document.createElement("p");
        paragraph.textContent = text;

        cell.appendChild(paragraph);

        return cell;
    }


    // 상태 뱃지 생성
    function createBadge(text, className) {
        const badge = document.createElement("span");

        badge.className = `status-btn ${className}`;
        badge.textContent = text;

        return badge;
    }


    // 근태 상태 셀 생성
    function createStatusCell(attendance) {
        const cell = document.createElement("td");
        cell.className = "min-width";

        const status = attendance.status;
        const title = attendance.statusTitle;

        if (!title && !status) {
            cell.appendChild(createBadge("미출근", "light-btn"));
            return cell;
        }

        let className = "light-btn";

        if (status === "NORMAL") {
            className = "success-btn";
        } else if (status === "ABSENT") {
            className = "close-btn";
        }

        cell.appendChild(createBadge(title || status, className));

        return cell;
    }


    // 특이 사항 셀 생성
    function createSpecialNotesCell(attendance) {
        const cell = document.createElement("td");
        cell.className = "min-width";

        const isLate = attendance.late === true;
        const isEarlyLeave = attendance.earlyLeave === true;

        if (!isLate && !isEarlyLeave) {
            const muted = document.createElement("span");

            muted.className = "text-muted";
            muted.textContent = "-";

            cell.appendChild(muted);

            return cell;
        }

        if (isLate) {
            cell.appendChild(createBadge("지각", "close-btn"));
        }

        if (isLate && isEarlyLeave) {
            const separator = document.createElement("span");
            separator.textContent = " · ";

            cell.appendChild(separator);
        }

        if (isEarlyLeave) {
            cell.appendChild(createBadge("조퇴", "close-btn"));
        }

        return cell;
    }


    // 근태 목록 출력
    function renderAttendanceRows(attendances) {
        attendanceRows.replaceChildren();

        if (!attendances || attendances.length === 0) {
            showTableMessage("조회된 출퇴근 기록이 없습니다.");
            return;
        }

        attendances.forEach((attendance) => {

            const row = document.createElement("tr");

            // 날짜
            row.appendChild(
                createCell(formatWorkDate(attendance.workDate))
            );

            // 출근 시간
            row.appendChild(
                createCell(
                    attendance.clockInTime
                        ? formatTime(attendance.clockInTime)
                        : "미출근"
                )
            );

            // 퇴근 시간
            row.appendChild(
                createCell(formatTime(attendance.clockOutTime))
            );

            // 근태 상태
            row.appendChild(
                createStatusCell(attendance)
            );

            // 특이 사항
            row.appendChild(
                createSpecialNotesCell(attendance)
            );

            attendanceRows.appendChild(row);
        });
    }


    // 페이지 버튼 생성
    function createPageButton(label, pageNumber, disabled, active = false) {
        const item = document.createElement("li");

        item.className =
            `page-item${disabled ? " disabled" : ""}${active ? " active" : ""}`;

        const button = document.createElement("button");

        button.type = "button";
        button.className = "page-link";
        button.textContent = label;
        button.disabled = disabled;

        if (!disabled) {
            button.addEventListener("click", () => {
                loadAttendance(pageNumber);
            });
        }

        item.appendChild(button);

        return item;
    }


    // 페이지네이션 출력
    function renderPagination(pageData) {
        pagination.replaceChildren();

        const totalPages = pageData.totalPages ?? 0;
        const currentPage = pageData.number ?? 0;

        if (totalPages <= 1) return;

        const nav = document.createElement("nav");
        nav.setAttribute("aria-label", "출퇴근 목록 페이지");

        const list = document.createElement("ul");
        list.className = "pagination";

        // 이전
        list.appendChild(
            createPageButton(
                "이전",
                currentPage - 1,
                pageData.first === true
            )
        );

        // 페이지 번호
        for (let page = 0; page < totalPages; page++) {
            list.appendChild(
                createPageButton(
                    String(page + 1),
                    page,
                    false,
                    page === currentPage
                )
            );
        }

        // 다음
        list.appendChild(
            createPageButton(
                "다음",
                currentPage + 1,
                pageData.last === true
            )
        );

        nav.appendChild(list);
        pagination.appendChild(nav);
    }


    // REST API 호출
    async function loadAttendance(page = 0) {

        clearError();
        showTableMessage("조회 중입니다.");

        const from = fromInput.value;
        const to = toInput.value;

        // 날짜 유효성 검사
        if (from && to && from > to) {
            showTableMessage("조회된 출퇴근 기록이 없습니다.");
            showError("시작일은 종료일보다 늦을 수 없습니다.");

            pagination.replaceChildren();

            return;
        }

        const params = new URLSearchParams({
            page: String(page),
            size: String(PAGE_SIZE)
        });

        if (from) params.set("from", from);
        if (to) params.set("to", to);

        try {

            const response = await fetch(
                `${API_URL}?${params.toString()}`,
                {
                    method: "GET",
                    headers: {
                        "Accept": "application/json"
                    }
                }
            );

            if (!response.ok) {
                let message = "출퇴근 현황을 불러오지 못했습니다.";

                try {
                    const errorBody = await response.json();

                    message =
                        errorBody.message ||
                        errorBody.error ||
                        message;

                } catch (_) {
                    // JSON이 아닌 오류 응답
                }

                throw new Error(message);
            }

            const pageData = await response.json();

            // 근태 목록 출력
            renderAttendanceRows(pageData.content);

            // 페이지네이션 출력
            renderPagination(pageData);

        } catch (error) {

            showTableMessage("출퇴근 현황을 불러오지 못했습니다.");
            pagination.replaceChildren();

            showError(
                error.message ||
                "서버와 통신하는 중 오류가 발생했습니다."
            );

            console.error("출퇴근 현황 조회 실패:", error);
        }
    }


    // 검색 버튼
    filterForm.addEventListener("submit", (event) => {
        event.preventDefault();

        loadAttendance(0);
    });


    // 오늘 날짜 버튼
    resetButton.addEventListener("click", () => {

        const today = getToday();

        fromInput.value = today;
        toInput.value = today;

        loadAttendance(0);
    });


    // 최초 진입 시 오늘 날짜 조회
    const today = getToday();

    fromInput.value = today;
    toInput.value = today;

    loadAttendance(0);

});
