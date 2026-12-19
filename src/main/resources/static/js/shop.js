(() => {
    const still = matchMedia('(prefers-reduced-motion: reduce)').matches;

    // 1. Opening presentation, once per visit
    if (!still && !sessionStorage.getItem('intro')) {
        sessionStorage.setItem('intro', '1');
        const o = document.createElement('div');
        o.className = 'intro';
        o.innerHTML = '<div class="intro-word">'
            + [...'Veloura'].map((c, i) => `<span style="--i:${i}">${c}</span>`).join('')
            + '</div><p>Bags · Boots · Sneakers</p>';
        document.body.append(o);
        setTimeout(() => o.classList.add('out'), 1700);
        setTimeout(() => o.remove(), 2700);
    }
    if (still) return;

    // 3. Reveal on scroll, left to right
    if (!('IntersectionObserver' in window)) return;
    const io = new IntersectionObserver(entries => entries.forEach(e => {
        if (!e.isIntersecting) return;
        e.target.classList.add('in');
        setTimeout(() => e.target.style.transitionDelay = '', 1200);
        io.unobserve(e.target);
    }), { threshold: .12 });
    document.querySelectorAll('main h1, .card, .box, .order, .pd-media, .pd-info > *, .stage .info').forEach((el, i) => {
        el.classList.add('rv');
        el.style.transitionDelay = (i % 6) * 90 + 'ms';
        io.observe(el);
    });
})();

// 4. About: scroll so the section sits in the middle of the screen
(() => {
    const about = document.getElementById('about');
    if (!about) return;
    const show = () => about.scrollIntoView({ behavior: 'smooth', block: 'center' });
    document.querySelectorAll('[data-about]').forEach(a => a.onclick = e => {
        e.preventDefault();
        history.replaceState(null, '', '#about');
        show();
    });
    if (location.hash === '#about') setTimeout(show, 400);
})();

// 5. Mini bag: slides in from the right
(() => {
    const drawer = document.getElementById('drawer');
    if (!drawer) return;
    const overlay = document.querySelector('.overlay'), body = document.getElementById('drawerBody');
    const token = document.getElementById('csrf').value, badge = document.getElementById('bagCount');
    document.body.append(overlay, drawer);               // out of the blurred header

    const open = () => {
        drawer.inert = false;
        drawer.classList.add('open'); overlay.classList.add('open'); document.body.classList.add('lock');
        drawer.querySelector('[data-close]').focus();
    };
    const close = () => {
        drawer.classList.remove('open'); overlay.classList.remove('open'); document.body.classList.remove('lock');
        drawer.inert = true;
    };

    async function send(path, data) {
        const res = await fetch(path, {
            method: data ? 'POST' : 'GET',
            headers: { 'X-CSRF-TOKEN': token, 'X-Requested-With': 'fetch' },
            body: data && new URLSearchParams(data)
        });
        if (!res.ok) { body.textContent = 'Something went wrong. Please try again.'; return; }
        body.innerHTML = await res.text();                  // HTML written by our own server
        const count = body.firstElementChild.dataset.count;
        if (badge && badge.textContent !== count) {
            badge.textContent = count;
            badge.animate([{ scale: 1 }, { scale: 1.4 }, { scale: 1 }], { duration: 400 });
        }
    }

    document.getElementById('bagBtn').onclick = e => { e.preventDefault(); open(); send('/cart/mini'); };
    document.querySelectorAll('[data-close]').forEach(b => b.onclick = close);
    addEventListener('keydown', e => { if (e.key === 'Escape') close(); });

    drawer.addEventListener('click', e => {
        const b = e.target.closest('[data-act]');
        if (!b) return;
        const { act, id, qty } = b.dataset;
        if (act === 'remove') send('/cart/remove', { variantId: id });
        else send('/cart/update', { variantId: id, quantity: act === 'inc' ? +qty + 1 : +qty - 1 });
    });

    // "Add to bag" on the product page opens the panel; "Order now" still goes to checkout
    document.querySelectorAll('form[action$="/cart/add"]').forEach(f => f.addEventListener('submit', async e => {
        if (e.submitter && e.submitter.formAction.endsWith('/checkout/now')) return;
        e.preventDefault();
        open();
        await send('/cart/add', Object.fromEntries(new FormData(f)));
    }));
})();

// 6. Wishlist hearts
(() => {
    const csrf = document.getElementById('csrf')?.value;          // token from the mini bag panel
    const counter = document.getElementById('wishCount');

    document.addEventListener('click', async e => {
        const btn = e.target.closest('.heart');
        if (!btn) return;
        e.preventDefault();
        const was = btn.classList.contains('on');
        const show = on => document.querySelectorAll(`.heart[data-id="${btn.dataset.id}"]`).forEach(h => {
            h.classList.toggle('on', on);
            h.setAttribute('aria-pressed', on);
        });
        show(!was);                                                  // instant feedback
        try {
            const res = await fetch('/wishlist/toggle', {
                method: 'POST',
                headers: { 'X-CSRF-TOKEN': csrf, 'X-Requested-With': 'fetch' },
                body: new URLSearchParams({ productId: btn.dataset.id })
            });
            if (!res.ok) throw new Error(res.status);
            const { liked, count } = await res.json();
            show(liked);
            if (counter) { counter.textContent = count; counter.hidden = count === 0; }
            if (liked) { btn.classList.add('pop'); setTimeout(() => btn.classList.remove('pop'), 500); }
            const card = btn.closest('[data-wishlist] .card');         // on the wishlist page, unliking removes the card
            if (card && !liked) {
                card.remove();
                if (!document.querySelector('[data-wishlist] .card')) location.reload();
            }
        } catch (err) {
            show(was);                                                 // something failed: undo
        }
    });
})();

// 2. 3D tilt and shine on the photo of each product card, also for cards added later by "Load more"
(() => {
    if (matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    let current = null;
    const reset = () => { if (current) { current.style.transform = ''; current.style.setProperty('--go', 0); current = null; } };
    document.addEventListener('pointermove', e => {
        const shot = e.pointerType === 'touch' ? null : e.target.closest?.('.card .shot');
        if (current && current !== shot) reset();
        if (!shot) return;
        current = shot;
        const r = shot.getBoundingClientRect(), x = (e.clientX - r.left) / r.width, y = (e.clientY - r.top) / r.height;
        shot.style.transform = `perspective(800px) rotateY(${(x - .5) * 12}deg) rotateX(${(.5 - y) * 12}deg)`;
        shot.style.setProperty('--gx', x * 100 + '%'); shot.style.setProperty('--gy', y * 100 + '%'); shot.style.setProperty('--go', 1);
    });
    document.documentElement.addEventListener('mouseleave', reset);
})();

// 10. Shop page: "view by" 3, 4 or 6 products per row
(() => {
    const grid = document.querySelector('.shop .grid');
    if (!grid) return;
    const buttons = [...document.querySelectorAll('[data-cols]')];
    const set = n => {
        grid.dataset.cols = n;
        buttons.forEach(b => b.setAttribute('aria-pressed', b.dataset.cols === String(n)));
        try { localStorage.setItem('cols', n); } catch (e) {}
    };
    buttons.forEach(b => b.onclick = () => set(b.dataset.cols));
    let saved = null;
    try { saved = localStorage.getItem('cols'); } catch (e) {}
    set(['3', '4', '6'].includes(saved) ? saved : '4');
})();

// 7. FAQ accordion
document.querySelectorAll('.qa button').forEach(b => b.onclick = () => {
    const open = b.parentElement.classList.toggle('open');
    b.setAttribute('aria-expanded', open);
});

// 8. 3D product viewer: hover tilt, drag to turn, snap to a face
(() => {
    const card = document.getElementById('vCard');
    if (!card) return;
    const glare = card.querySelector('.glare');
    let base = 0, tiltX = 0, tiltY = 0, startX = 0, startBase = 0, drag = false, timer;
    const paint = () => { card.style.setProperty('--ry', base + tiltY + 'deg'); card.style.setProperty('--rx', tiltX + 'deg'); };
    const settle = change => {
        card.classList.add('settle'); change(); paint();
        clearTimeout(timer); timer = setTimeout(() => card.classList.remove('settle'), 950);
    };

    card.addEventListener('pointerdown', e => {
        drag = true; startX = e.clientX; startBase = base; tiltX = tiltY = 0;
        card.setPointerCapture(e.pointerId); card.classList.remove('settle'); card.classList.add('drag');
    });
    card.addEventListener('pointermove', e => {
        const r = card.getBoundingClientRect(), x = (e.clientX - r.left) / r.width, y = (e.clientY - r.top) / r.height;
        glare.style.setProperty('--gx', x * 100 + '%'); glare.style.setProperty('--gy', y * 100 + '%'); glare.style.setProperty('--go', .9);
        if (drag) base = startBase + (e.clientX - startX) * .6;
        else { tiltY = (x - .5) * 16; tiltX = (.5 - y) * 10; }
        paint();
    });
    const release = () => {
        if (!drag) return;
        drag = false; card.classList.remove('drag');
        settle(() => { base = Math.round(base / 180) * 180; tiltX = tiltY = 0; });
    };
    card.addEventListener('pointerup', release);
    card.addEventListener('pointercancel', release);
    card.addEventListener('pointerleave', () => { glare.style.setProperty('--go', 0); if (!drag) settle(() => { tiltX = tiltY = 0; }); });
    document.getElementById('vFlip').onclick = () => settle(() => { base += 180; });
})();


// 9. WhatsApp: open the app directly; on a computer without the app, open WhatsApp Web
document.addEventListener('click', e => {
    const a = e.target.closest('a[data-wa]');
    if (!a) return;
    e.preventDefault();
    const q = `phone=${a.dataset.wa}&text=${encodeURIComponent(a.dataset.text || '')}`;
    const app = 'whatsapp://send?' + q, web = 'https://web.whatsapp.com/send?' + q;
    if (/android|iphone|ipad|ipod/i.test(navigator.userAgent)) { location.href = app; return; }
    let opened = false;
    const mark = () => opened = true;                  // the page lost focus, so the app opened
    addEventListener('blur', mark, { once: true });
    location.href = app;
    setTimeout(() => { removeEventListener('blur', mark); if (!opened) window.open(web, '_blank', 'noopener'); }, 1500);
});


// 11. Header shrinks on scroll; back-to-top button; gold progress line
(() => {
    const nav = document.querySelector('.nav');
    const bar = Object.assign(document.createElement('div'), { className: 'progress' });
    const up = Object.assign(document.createElement('button'), { className: 'totop', type: 'button', textContent: '↑' });
    up.setAttribute('aria-label', 'Back to top');
    up.onclick = () => scrollTo({ top: 0, behavior: 'smooth' });
    document.body.append(bar, up);
    const update = () => {
        const max = document.documentElement.scrollHeight - innerHeight;
        bar.style.setProperty('--p', max > 0 ? scrollY / max : 0);
        nav?.classList.toggle('scrolled', scrollY > 24);
        up.classList.toggle('show', scrollY > 700);
    };
    update();
    addEventListener('scroll', update, { passive: true });
})();

// 12. A few gold sparks drift up in the hero
(() => {
    const hero = document.getElementById('hero');
    if (!hero || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    for (let i = 0; i < 14; i++) {
        const s = document.createElement('i');
        s.className = 'spark';
        s.style.cssText = `left:${Math.random() * 100}%;top:${40 + Math.random() * 55}%;--s:${2 + Math.random() * 4}px;`
            + `--t:${6 + Math.random() * 6}s;--d:${-Math.random() * 10}s;--x:${Math.random() * 60 - 30}px`;
        hero.append(s);
    }
})();