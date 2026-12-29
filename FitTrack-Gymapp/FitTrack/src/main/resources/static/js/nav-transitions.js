(() => {
    const TAB_ROUTES = [
        '/member/dashboard',
        '/member/workout',
        '/member/progress',
        '/member/profile',
    ];
    const STORAGE_KEY = 'ft_nav_transition';
    const ENTER_DURATION_MS = 320;
    const ENTER_STAGGER_MS = 48;
    const EXIT_DURATION_MS = 280;
    const EXIT_STAGGER_MS = 36;
    const MAX_STAGGER_ITEMS = 10;
    const MAX_EXIT_STAGGER_ITEMS = 5;

    const normalizePath = (href) => {
        try {
            const url = new URL(href, window.location.origin);
            if (url.origin !== window.location.origin) return null;
            return url.pathname.replace(/\/+$/, '') || '/';
        } catch {
            return null;
        }
    };

    const getTabIndex = (pathname) => TAB_ROUTES.indexOf(pathname);
    const currentIdx = getTabIndex(normalizePath(window.location.href));
    if (currentIdx === -1) return;

    const mainEl = document.querySelector('main');
    const bottomNav = document.querySelector('.bottom-nav[aria-label="Navigasi Utama"]');
    let isTransitioning = false;
    let slidingPill = null;

    const setPillIndex = (idx, animate = true) => {
        if (!slidingPill || !bottomNav) return;
        const items = bottomNav.querySelectorAll('.bottom-nav-item');
        if (!items.length || idx < 0 || idx >= items.length) return;

        if (!animate) {
            const prevTransition = slidingPill.style.transition;
            slidingPill.style.transition = 'none';
            slidingPill.style.transform = `translate3d(${idx * 100}%, 0, 0)`;
            void slidingPill.offsetWidth;
            slidingPill.style.transition = prevTransition;
        } else {
            slidingPill.style.transform = `translate3d(${idx * 100}%, 0, 0)`;
        }

        items.forEach((item, i) => {
            item.classList.toggle('active', i === idx);
        });
    };

    const initSlidingPill = (initialIdx) => {
        if (!bottomNav) return;
        const items = bottomNav.querySelectorAll('.bottom-nav-item');
        if (items.length !== TAB_ROUTES.length) return;

        bottomNav.classList.add('has-sliding-pill');
        slidingPill = document.createElement('span');
        slidingPill.className = 'bottom-nav-pill';
        slidingPill.setAttribute('aria-hidden', 'true');
        slidingPill.style.width = `calc((100% - 16px) / ${items.length})`;
        bottomNav.insertBefore(slidingPill, bottomNav.firstChild);
        setPillIndex(initialIdx, false);
    };

    const isElementVisible = (el) => {
        if (!el || el.nodeType !== 1) return false;
        const style = window.getComputedStyle(el);
        return style.display !== 'none' && style.visibility !== 'hidden';
    };

    const collectFromContainer = (container, out) => {
        Array.from(container.children).forEach((child) => {
            if (!isElementVisible(child)) return;

            if (child.classList.contains('grid') || child.id === 'exerciseList') {
                const subItems = Array.from(child.children).filter(isElementVisible);
                if (subItems.length) {
                    subItems.forEach((item) => out.push(item));
                    return;
                }
            }

            if (child.id && child.id.startsWith('tab-')) {
                Array.from(child.children).forEach((tabChild) => {
                    if (isElementVisible(tabChild)) out.push(tabChild);
                });
                return;
            }

            out.push(child);

            const listHolders = child.querySelectorAll('#sideRoutines, #historyList, #prList, #measureHistory');
            listHolders.forEach((holder) => {
                if (!isElementVisible(holder)) return;
                Array.from(holder.children)
                    .filter(isElementVisible)
                    .slice(0, 6)
                    .forEach((li) => out.push(li));
            });
        });
    };

    const getStaggerTargets = (root = mainEl) => {
        if (!root) return [];
        const targets = [];
        collectFromContainer(root, targets);
        return targets;
    };

    const clearAnimClasses = (targets) => {
        document.documentElement.classList.remove('ft-prep-enter', 'ft-dir-fwd', 'ft-dir-back');
        targets.forEach((el) => {
            el.classList.remove('ft-stagger-enter', 'ft-stagger-exit', 'ft-dir-fwd', 'ft-dir-back');
            el.style.removeProperty('--ft-delay');
        });
    };

    const runEnterAnimation = (dir, root = mainEl) => {
        const targets = getStaggerTargets(root);
        clearAnimClasses(targets);
        if (!targets.length) return;

        const dirClass = dir >= 0 ? 'ft-dir-fwd' : 'ft-dir-back';
        document.documentElement.classList.add(dirClass);

        targets.forEach((el, idx) => {
            const delay = Math.min(idx, MAX_STAGGER_ITEMS) * ENTER_STAGGER_MS;
            el.style.setProperty('--ft-delay', `${delay}ms`);
            el.classList.add('ft-stagger-enter', dirClass);
        });

        const totalMs = Math.min(targets.length - 1, MAX_STAGGER_ITEMS) * ENTER_STAGGER_MS + ENTER_DURATION_MS + 60;
        window.setTimeout(() => {
            targets.forEach((el) => {
                el.classList.remove('ft-stagger-enter', 'ft-dir-fwd', 'ft-dir-back');
                el.style.removeProperty('--ft-delay');
            });
            document.documentElement.classList.remove('ft-dir-fwd', 'ft-dir-back');
        }, totalMs);
    };

    const navigateToTab = (targetIdx, targetHref) => {
        if (isTransitioning || targetIdx === currentIdx || targetIdx < 0 || targetIdx >= TAB_ROUTES.length) {
            return;
        }
        isTransitioning = true;

        const dir = targetIdx > currentIdx ? 1 : -1;
        const dirClass = dir > 0 ? 'ft-dir-fwd' : 'ft-dir-back';
        const url = targetHref || TAB_ROUTES[targetIdx];

        try {
            window.sessionStorage.setItem(
                STORAGE_KEY,
                JSON.stringify({ fromIdx: currentIdx, toIdx: targetIdx, dir, ts: Date.now() })
            );
        } catch (_) {}

        setPillIndex(targetIdx, true);

        const targets = getStaggerTargets(mainEl);
        if (!targets.length || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
            window.location.href = url;
            return;
        }

        document.documentElement.classList.remove('ft-dir-fwd', 'ft-dir-back', 'ft-prep-enter');
        document.documentElement.classList.add(dirClass);

        if (mainEl) {
            mainEl.classList.remove('ft-swipe-dragging', 'ft-swipe-snap');
            mainEl.style.transform = '';
            mainEl.style.opacity = '';
        }

        targets.forEach((el, idx) => {
            const delay = Math.min(idx, MAX_EXIT_STAGGER_ITEMS) * EXIT_STAGGER_MS;
            el.classList.remove('ft-stagger-enter');
            el.style.setProperty('--ft-delay', `${delay}ms`);
            el.classList.add('ft-stagger-exit', dirClass);
        });

        const totalExitMs = Math.min(targets.length - 1, MAX_EXIT_STAGGER_ITEMS) * EXIT_STAGGER_MS + EXIT_DURATION_MS;
        window.setTimeout(() => {
            window.location.href = url;
        }, totalExitMs);
    };

    document.addEventListener('click', (e) => {
        const anchor = e.target.closest('a[href]');
        if (!anchor) return;
        if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || anchor.target === '_blank') return;

        const path = normalizePath(anchor.getAttribute('href'));
        const targetIdx = getTabIndex(path);
        if (targetIdx === -1) return;

        e.preventDefault();
        if (targetIdx !== currentIdx) {
            navigateToTab(targetIdx, anchor.href);
        }
    });

    const isSwipeBlocked = (target) => {
        if (!target) return false;
        if (target.closest('input, textarea, select, [contenteditable="true"]')) return true;
        if (document.querySelector('#restOverlay.active, .sheet-modal.active, #addMemberModal.flex')) return true;

        let cur = target;
        while (cur && cur !== mainEl && cur !== document.body) {
            const st = window.getComputedStyle(cur);
            if ((st.overflowX === 'auto' || st.overflowX === 'scroll') && cur.scrollWidth > cur.clientWidth + 4) {
                return true;
            }
            cur = cur.parentElement;
        }
        return false;
    };

    let touchStartX = 0;
    let touchStartY = 0;
    let touchStartTime = 0;
    let swipeLock = null;
    let activeTouch = false;

    const resetSwipeDrag = () => {
        if (!mainEl) return;
        mainEl.classList.remove('ft-swipe-dragging');
        mainEl.classList.add('ft-swipe-snap');
        mainEl.style.transform = '';
        mainEl.style.opacity = '';
        window.setTimeout(() => mainEl.classList.remove('ft-swipe-snap'), 300);
    };

    document.addEventListener('touchstart', (e) => {
        if (isTransitioning || e.touches.length !== 1) return;
        if (isSwipeBlocked(e.target)) return;

        activeTouch = true;
        swipeLock = null;
        touchStartX = e.touches[0].clientX;
        touchStartY = e.touches[0].clientY;
        touchStartTime = Date.now();
    }, { passive: true });

    document.addEventListener('touchmove', (e) => {
        if (!activeTouch || isTransitioning || e.touches.length !== 1) return;

        const dx = e.touches[0].clientX - touchStartX;
        const dy = e.touches[0].clientY - touchStartY;

        if (!swipeLock) {
            if (Math.abs(dx) < 14 && Math.abs(dy) < 14) return;
            if (Math.abs(dy) >= Math.abs(dx) * 0.85) {
                swipeLock = 'vertical';
                activeTouch = false;
                return;
            }
            if (Math.abs(dx) > Math.abs(dy) * 1.35) {
                swipeLock = 'horizontal';
                if (mainEl) {
                    mainEl.classList.remove('ft-swipe-snap');
                    mainEl.classList.add('ft-swipe-dragging');
                }
            }
        }

        if (swipeLock === 'horizontal' && mainEl) {

            const atEdge = (currentIdx === 0 && dx > 0) || (currentIdx === TAB_ROUTES.length - 1 && dx < 0);
            const damp = atEdge ? 0.14 : 0.3;
            const shift = Math.max(-56, Math.min(56, dx * damp));
            const fade = atEdge ? 1 : Math.max(0.84, 1 - Math.abs(dx) / 650);
            mainEl.style.transform = `translate3d(${shift}px, 0, 0)`;
            mainEl.style.opacity = String(fade);
        }
    }, { passive: true });

    const handleTouchEnd = (e) => {
        if (!activeTouch) return;
        activeTouch = false;

        if (swipeLock !== 'horizontal') {
            swipeLock = null;
            return;
        }
        swipeLock = null;

        const touch = (e.changedTouches && e.changedTouches[0]) || null;
        if (!touch) {
            resetSwipeDrag();
            return;
        }

        const dx = touch.clientX - touchStartX;
        const dy = touch.clientY - touchStartY;
        const dt = Date.now() - touchStartTime;
        const isTrigger = (Math.abs(dx) >= 64 || (Math.abs(dx) >= 40 && dt < 240)) && Math.abs(dx) > Math.abs(dy) * 1.25;

        if (!isTrigger) {
            resetSwipeDrag();
            return;
        }

        const nextIdx = dx < 0 ? currentIdx + 1 : currentIdx - 1;
        if (nextIdx < 0 || nextIdx >= TAB_ROUTES.length) {
            resetSwipeDrag();
            return;
        }

        navigateToTab(nextIdx, TAB_ROUTES[nextIdx]);
    };

    document.addEventListener('touchend', handleTouchEnd, { passive: true });
    document.addEventListener('touchcancel', () => {
        activeTouch = false;
        swipeLock = null;
        resetSwipeDrag();
    }, { passive: true });

    window.addEventListener('pageshow', (e) => {
        isTransitioning = false;
        if (mainEl) {
            mainEl.classList.remove('ft-swipe-dragging', 'ft-swipe-snap');
            mainEl.style.transform = '';
            mainEl.style.opacity = '';
        }
        clearAnimClasses(getStaggerTargets(mainEl));
        setPillIndex(currentIdx, false);
        if (e.persisted) {
            runEnterAnimation(0, mainEl);
        }
    });

    initSlidingPill(currentIdx);

    let pending = null;
    try {
        const raw = window.sessionStorage.getItem(STORAGE_KEY);
        if (raw) {
            window.sessionStorage.removeItem(STORAGE_KEY);
            const parsed = JSON.parse(raw);
            if (parsed && parsed.toIdx === currentIdx && Date.now() - parsed.ts < 5000) {
                pending = parsed;
            }
        }
    } catch (_) {}

    if (pending) {
        runEnterAnimation(pending.dir, mainEl);
    } else {

        document.documentElement.classList.remove('ft-prep-enter');
        runEnterAnimation(1, mainEl);
    }

    window.FTNavTransitions = {
        animateContainer: (container, dir = 1) => runEnterAnimation(dir, container),
        navigateToTab,
    };
})();
