window.VacationCommon = (function () {
    const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토'];

    const STATUS = {
        PENDING:  { text: '결재 중', cls: 'warning-btn' },
        APPROVED: { text: '승인',   cls: 'success-btn' },
        REJECTED: { text: '반려',   cls: 'close-btn' },
        CANCELED: { text: '취소',   cls: 'light-btn' }
    };
    const STEP_TEXT = { PENDING: '대기', APPROVED: '승인', REJECTED: '반려' };

    // textContent만 사용해서 사용자 입력(사유 등)이 HTML로 해석되지 않게 합니다.
    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = text;
        return node;
    }

    function cell(child) {
        const td = el('td', 'min-width');
        td.appendChild(child);
        return td;
    }

    function fmtDate(s) {
        const day = WEEKDAYS[new Date(s + 'T00:00:00').getDay()];
        return s + ' (' + day + ')';
    }

    function period(start, end) {
        return start === end ? fmtDate(start) : fmtDate(start) + ' ~ ' + fmtDate(end);
    }

    function days(n) {
        return (n === 0.5 ? '0.5' : String(n)) + '일';
    }

    function statusBadge(status) {
        const s = STATUS[status] || { text: status, cls: 'light-btn' };
        return el('span', 'status-btn ' + s.cls, s.text);
    }

    // 결재 단계 표시: "1차 홍길동 · 승인"
    function stepText(v, s) {
        if (v.status === 'CANCELED') return '취소';
        if (s.status === 'PENDING' && v.status === 'REJECTED') return '미진행';
        return STEP_TEXT[s.status] || s.status;
    }

    function stepsView(v) {
        const box = el('div', 'text-sm');
        if (!v.steps || v.steps.length === 0) {
            box.appendChild(el('span', 'text-muted', '결재 없음'));
            return box;
        }
        v.steps.forEach(function (s) {
            const cls = s.status === 'APPROVED' ? 'text-success'
                : s.status === 'REJECTED' ? 'text-danger' : 'text-muted';
            const span = el('span', cls, s.order + '차 ' + s.approverName + ' · ' + stepText(v, s));
            if (s.comment) span.title = s.comment;
            const line = el('div');
            line.appendChild(span);
            box.appendChild(line);
        });
        const rejected = v.steps.find(function (s) { return s.status === 'REJECTED' && s.comment; });
        if (rejected) {
            box.appendChild(el('div', 'text-danger', '반려 사유: ' + rejected.comment));
        }
        return box;
    }

    // ---------- 요청 (CSRF, 로그인 만료, 에러 메시지 처리) ----------
    async function request(url, options) {
        const opt = options || {};
        const method = opt.method || 'GET';
        const root = document.getElementById('vacation-page');
        const headers = { 'Accept': 'application/json' };

        if (method !== 'GET') {
            headers['Content-Type'] = 'application/json';
            if (root && root.dataset.csrf) {
                headers[root.dataset.csrfHeader] = root.dataset.csrf;
            }
        }

        const res = await fetch(url, {
            method: method,
            headers: headers,
            body: opt.body ? JSON.stringify(opt.body) : undefined
        });

        if (res.redirected) {            // 세션 만료 → 로그인 페이지로
            window.location.reload();
            return null;
        }
        if (!res.ok) {
            let message = '요청에 실패했습니다. (' + res.status + ')';
            try {
                const data = await res.json();
                if (data && data.message) message = data.message;
            } catch (e) { /* 본문이 JSON이 아니면 기본 메시지 사용 */ }
            throw new Error(message);
        }
        const text = await res.text();
        return text ? JSON.parse(text) : null;
    }

    // ---------- 페이지네이션 ----------
    function pageItem(label, page, disabled, active, onPage) {
        const li = el('li', 'page-item' + (disabled ? ' disabled' : '') + (active ? ' active' : ''));
        const a = el('a', 'page-link', label);
        a.href = '#';
        a.addEventListener('click', function (e) {
            e.preventDefault();
            if (!disabled && !active) onPage(page);
        });
        li.appendChild(a);
        return li;
    }

    function renderPager(pagerEl, current, total, onPage) {
        if (total <= 1) { pagerEl.replaceChildren(); return; }

        let start = Math.max(0, current - 2);
        const end = Math.min(total - 1, start + 4);
        start = Math.max(0, end - 4);

        const items = [pageItem('이전', current - 1, current === 0, false, onPage)];
        for (let p = start; p <= end; p++) {
            items.push(pageItem(String(p + 1), p, false, p === current, onPage));
        }
        items.push(pageItem('다음', current + 1, current >= total - 1, false, onPage));
        pagerEl.replaceChildren.apply(pagerEl, items);
    }

    // ---------- 현재 페이지를 주소에 보관 (새로고침해도 유지) ----------
    function pageFromUrl() {
        return Math.max(0, parseInt(new URLSearchParams(location.search).get('page'), 10) || 0);
    }

    function savePage(page) {
        const url = new URL(location.href);
        url.searchParams.set('page', page);
        history.replaceState(null, '', url);
    }

    function messageRow(colSpan, text, cls) {
        const tr = document.createElement('tr');
        const td = el('td', cls || 'text-center py-4', text);
        td.colSpan = colSpan;
        tr.appendChild(td);
        return tr;
    }

    return {
        el: el, cell: cell, period: period, days: days,
        statusBadge: statusBadge, stepsView: stepsView,
        request: request, renderPager: renderPager,
        pageFromUrl: pageFromUrl, savePage: savePage, messageRow: messageRow
    };
})();