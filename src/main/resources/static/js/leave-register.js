window.LeaveRegister = (function () {

    /**
     * 관리자 휴가 직접 등록 폼 초기화
     * options.api          등록 POST 주소 (/api/admin/leaves)
     * options.userApi      직원 검색 주소
     * options.onRegistered 등록 성공 후 호출 (선택)
     * 반환: { reset } → 폼을 처음 상태로 되돌림 (모달을 열 때 호출)
     *
     * 폼 요소를 id로 찾기 때문에 한 페이지에 폼은 하나만 둘 수 있습니다.
     */
    function init(options) {
        const C = window.VacationCommon;
        const USER_PAGE_SIZE = 50;

        const form = document.getElementById('register-form');
        if (!form) return null;

        const keywordEl = document.getElementById('user-keyword');
        const userEl = document.getElementById('user-select');
        const typeEl = document.getElementById('type');
        const startEl = document.getElementById('start');
        const endEl = document.getElementById('end');
        const reasonEl = document.getElementById('reason');
        const previewEl = document.getElementById('days-preview');
        const messageEl = document.getElementById('form-message');
        const submitBtn = document.getElementById('submit-btn');

        let userSeq = 0;
        let searchTimer = null;

        const fmt = function (d) { return d.toLocaleDateString('sv-SE'); };

        // ---------- 직원 검색 ----------
        async function searchUsers(keyword) {
            const seq = ++userSeq;
            try {
                const data = await C.request(options.userApi + '?keyword='
                    + encodeURIComponent(keyword) + '&size=' + USER_PAGE_SIZE);
                if (!data || seq !== userSeq) return;

                const previous = userEl.value;
                userEl.replaceChildren();
                if (data.content.length === 0) {
                    const none = new Option('검색 결과가 없습니다', '');
                    none.disabled = true;
                    userEl.appendChild(none);
                    return;
                }
                data.content.forEach(function (u) {
                    userEl.appendChild(new Option(u.name + ' (' + u.email + ')', u.id));
                });
                if (previous && Array.from(userEl.options).some(function (o) { return o.value === previous; })) {
                    userEl.value = previous;     // 검색 결과에 남아 있으면 선택 유지
                }
            } catch (err) {
                userEl.replaceChildren(new Option('직원 목록을 불러오지 못했습니다', ''));
            }
        }

        keywordEl.addEventListener('input', function () {
            clearTimeout(searchTimer);
            searchTimer = setTimeout(function () { searchUsers(keywordEl.value.trim()); }, 300);
        });

        // ---------- 기간/일수 ----------
        function isHalf() {
            return typeEl.value === 'HALF_AM' || typeEl.value === 'HALF_PM';
        }

        // 반차는 하루만 가능하므로 종료일을 시작일에 맞추고 잠급니다.
        function syncInputs() {
            if (isHalf()) {
                endEl.value = startEl.value;
                endEl.disabled = true;
            } else {
                endEl.disabled = false;
                endEl.min = startEl.value || '';
                if (endEl.value < startEl.value) endEl.value = startEl.value;
            }
        }

        // 주말을 제외한 일수 (서버와 같은 규칙). 잘못된 기간이면 null
        function countDays() {
            if (!startEl.value || !endEl.value || startEl.value > endEl.value) return null;
            if (isHalf()) return 0.5;

            const d = new Date(startEl.value + 'T00:00:00');
            const end = new Date(endEl.value + 'T00:00:00');
            if ((end - d) / 86400000 > 365) return null;

            let n = 0;
            while (d <= end) {
                const w = d.getDay();
                if (w !== 0 && w !== 6) n++;
                d.setDate(d.getDate() + 1);
            }
            return n;
        }

        function updatePreview() {
            syncInputs();
            const n = countDays();
            previewEl.textContent = n === null ? '기간을 확인해 주세요'
                : n === 0 ? '근무일이 없는 기간입니다'
                    : C.days(n) + ' (주말 제외)';
        }

        function showMessage(text, kind) {
            messageEl.textContent = text;
            messageEl.className = 'text-sm ms-3 ' + (kind === 'danger' ? 'text-danger' : 'text-success');
        }

        [typeEl, startEl, endEl].forEach(function (e) {
            e.addEventListener('change', updatePreview);
        });

        // ---------- 등록 ----------
        form.addEventListener('submit', async function (e) {
            e.preventDefault();
            showMessage('', 'success');

            if (!userEl.value) { showMessage('직원을 선택해 주세요.', 'danger'); return; }
            const n = countDays();
            if (n === null) { showMessage('기간을 확인해 주세요.', 'danger'); return; }
            if (n === 0) { showMessage('선택한 기간에 근무일(평일)이 없습니다.', 'danger'); return; }

            submitBtn.disabled = true;
            try {
                const created = await C.request(options.api, {
                    method: 'POST',
                    body: {
                        userId: Number(userEl.value),
                        type: typeEl.value,
                        startDate: startEl.value,
                        endDate: endEl.value,
                        reason: reasonEl.value.trim() || null
                    }
                });
                showMessage('휴가를 등록했습니다. (바로 확정)', 'success');
                reasonEl.value = '';
                if (options.onRegistered) options.onRegistered(created);
            } catch (err) {
                showMessage(err.message, 'danger');
            } finally {
                submitBtn.disabled = false;
            }
        });

        // ---------- 초기화 / 재설정 ----------
        function reset() {
            keywordEl.value = '';
            reasonEl.value = '';
            typeEl.value = 'ANNUAL';
            const today = fmt(new Date());
            startEl.value = today;
            endEl.value = today;
            showMessage('', 'success');
            updatePreview();
            userEl.replaceChildren();        // 이전 선택을 비우고 목록을 다시 불러옴
            searchUsers('');
        }

        reset();
        return { reset: reset };
    }

    return { init: init };
})();