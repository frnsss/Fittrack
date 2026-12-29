(() => {
    let modalEl = null;
    let nameEl = null;
    let planEl = null;
    let errEl = null;
    let confirmBtn = null;
    let cancelBtn = null;
    let pendingTarget = null;

    function createTrashSvg(sizeClass = 'w-4 h-4') {
        const ns = 'http://www.w3.org/2000/svg';
        const svg = document.createElementNS(ns, 'svg');
        svg.setAttribute('class', sizeClass);
        svg.setAttribute('fill', 'none');
        svg.setAttribute('stroke', 'currentColor');
        svg.setAttribute('stroke-width', '2');
        svg.setAttribute('viewBox', '0 0 24 24');
        svg.setAttribute('aria-hidden', 'true');

        const paths = [
            'M3 6h18',
            'M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6',
            'M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2',
            'M10 11v6',
            'M14 11v6',
        ];
        paths.forEach((d) => {
            const p = document.createElementNS(ns, 'path');
            p.setAttribute('stroke-linecap', 'round');
            p.setAttribute('stroke-linejoin', 'round');
            p.setAttribute('d', d);
            svg.appendChild(p);
        });
        return svg;
    }

    function ensureModal() {
        if (modalEl) return;

        modalEl = document.createElement('div');
        modalEl.id = 'deleteMemberConfirmModal';
        modalEl.setAttribute('role', 'dialog');
        modalEl.setAttribute('aria-modal', 'true');
        modalEl.setAttribute('aria-labelledby', 'delModalTitle');
        modalEl.className = 'fixed inset-0 z-[120] hidden items-center justify-center p-4 bg-black/80 backdrop-blur-sm';

        const card = document.createElement('div');
        card.className = 'w-full max-w-[380px] rounded-[24px] bg-[#18181B] border border-white/10 p-6 shadow-2xl space-y-4 text-center';

        const iconCircle = document.createElement('div');
        iconCircle.className = 'w-12 h-12 mx-auto rounded-full bg-red-500/15 border border-red-500/30 flex items-center justify-center text-red-400';
        iconCircle.appendChild(createTrashSvg('w-6 h-6'));

        const title = document.createElement('h2');
        title.id = 'delModalTitle';
        title.className = 'font-display text-lg font-bold tracking-tight text-white leading-snug';
        title.textContent = 'Hapus Member & Akhiri Membership?';

        const warning = document.createElement('p');
        warning.className = 'text-xs text-zinc-400 leading-relaxed';
        warning.textContent = 'Apakah Anda yakin ingin menghapus member ini? Jika dihapus, status membership akan segera BERAKHIR dan akses QR Code pintu otomatis gym TIDAK BISA DIGUNAKAN lagi.';

        const summaryBox = document.createElement('div');
        summaryBox.className = 'rounded-2xl bg-zinc-900/90 border border-white/10 p-3.5 text-xs text-left space-y-1.5';

        const rowName = document.createElement('div');
        rowName.className = 'flex items-center justify-between gap-2';
        const lblName = document.createElement('span');
        lblName.className = 'text-zinc-400';
        lblName.textContent = 'Nama';
        nameEl = document.createElement('span');
        nameEl.id = 'delModalMemberName';
        nameEl.className = 'font-bold text-white truncate max-w-[200px]';
        rowName.append(lblName, nameEl);

        const rowPlan = document.createElement('div');
        rowPlan.className = 'flex items-center justify-between gap-2';
        const lblPlan = document.createElement('span');
        lblPlan.className = 'text-zinc-400';
        lblPlan.textContent = 'Paket';
        planEl = document.createElement('span');
        planEl.id = 'delModalMemberPlan';
        planEl.className = 'font-semibold text-[#c6f806] truncate max-w-[200px]';
        rowPlan.append(lblPlan, planEl);

        summaryBox.append(rowName, rowPlan);

        errEl = document.createElement('p');
        errEl.className = 'hidden text-xs text-red-400 font-medium';

        const actions = document.createElement('div');
        actions.className = 'flex flex-col gap-2 pt-1';

        confirmBtn = document.createElement('button');
        confirmBtn.type = 'button';
        confirmBtn.id = 'delModalConfirmBtn';
        confirmBtn.className = 'touch-btn w-full bg-red-500 hover:bg-red-600 text-white text-xs font-bold';
        confirmBtn.textContent = 'Ya, Hapus & Nonaktifkan QR';

        cancelBtn = document.createElement('button');
        cancelBtn.type = 'button';
        cancelBtn.id = 'delModalCancelBtn';
        cancelBtn.className = 'touch-btn w-full bg-zinc-800 hover:bg-zinc-700 text-zinc-200 text-xs font-semibold';
        cancelBtn.textContent = 'Batal';

        actions.append(confirmBtn, cancelBtn);
        card.append(iconCircle, title, warning, summaryBox, errEl, actions);
        modalEl.appendChild(card);
        document.body.appendChild(modalEl);

        modalEl.addEventListener('click', (e) => {
            if (e.target === modalEl) closeModal();
        });
        cancelBtn.addEventListener('click', closeModal);
        confirmBtn.addEventListener('click', executeDelete);
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape' && modalEl && !modalEl.classList.contains('hidden')) {
                closeModal();
            }
        });
    }

    function openModal({ userId, memberName, planLabel, onSuccess }) {
        ensureModal();
        pendingTarget = { userId, memberName, planLabel, onSuccess };
        nameEl.textContent = memberName || 'Member';
        planEl.textContent = planLabel || 'Belum Aktif';
        errEl.classList.add('hidden');
        errEl.textContent = '';
        confirmBtn.disabled = false;
        confirmBtn.textContent = 'Ya, Hapus & Nonaktifkan QR';

        modalEl.classList.remove('hidden');
        modalEl.classList.add('flex');
    }

    function closeModal() {
        if (!modalEl) return;
        modalEl.classList.add('hidden');
        modalEl.classList.remove('flex');
        pendingTarget = null;
    }

    async function executeDelete() {
        if (!pendingTarget || !pendingTarget.userId) return;
        confirmBtn.disabled = true;
        confirmBtn.textContent = 'Menghapus...';
        errEl.classList.add('hidden');

        try {
            const res = await fetch('/api/admin/members/' + encodeURIComponent(pendingTarget.userId), {
                method: 'DELETE',
                headers: { 'Accept': 'application/json' }
            });
            if (!res.ok) {
                let msg = 'Gagal menghapus member.';
                try {
                    const errBody = await res.json();
                    if (errBody && errBody.error) msg = errBody.error;
                } catch (_) {}
                throw new Error(msg);
            }
            const cb = pendingTarget.onSuccess;
            closeModal();
            if (typeof cb === 'function') {
                await cb();
            } else {
                window.location.reload();
            }
        } catch (err) {
            errEl.textContent = err.message || 'Gagal menghapus member.';
            errEl.classList.remove('hidden');
            confirmBtn.disabled = false;
            confirmBtn.textContent = 'Ya, Hapus & Nonaktifkan QR';
        }
    }

    window.FTAdminDeleteModal = {
        open: openModal,
        close: closeModal,
        createTrashSvg,
    };
})();
