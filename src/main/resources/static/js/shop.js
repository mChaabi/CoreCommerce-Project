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

    // 2. 3D tilt on product cards (the home page has its own tilt code)
    if (!document.querySelector('.stage')) {
        document.querySelectorAll('.card').forEach(c => {
            c.onpointermove = e => {
                const r = c.getBoundingClientRect();
                c.style.transform = `perspective(800px) rotateY(${((e.clientX - r.left) / r.width - .5) * 14}deg)`
                    + ` rotateX(${(.5 - (e.clientY - r.top) / r.height) * 14}deg)`;
            };
            c.onpointerleave = () => c.style.transform = '';
        });
    }

    // 3. Reveal on scroll, left to right
    if (!('IntersectionObserver' in window)) return;
    const io = new IntersectionObserver(entries => entries.forEach(e => {
        if (!e.isIntersecting) return;
        e.target.classList.add('in');
        setTimeout(() => e.target.style.transitionDelay = '', 1200);
        io.unobserve(e.target);
    }), { threshold: .12 });
    document.querySelectorAll('main h1, .card, .box, .detail > *, .stage .info').forEach((el, i) => {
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