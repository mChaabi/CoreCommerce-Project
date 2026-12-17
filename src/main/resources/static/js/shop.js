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
