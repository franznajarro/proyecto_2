(function () {
  var nav = document.getElementById('nav');
  var btn = document.getElementById('menuBtn');
  if (nav && btn) {
    btn.addEventListener('click', function () {
      var abierto = nav.classList.toggle('open');
      btn.setAttribute('aria-expanded', abierto ? 'true' : 'false');
    });
  }
  document.querySelectorAll('[data-dismiss]').forEach(function (b) {
    b.addEventListener('click', function () { b.closest('.notice').hidden = true; });
  });
  document.querySelectorAll('.notice-ok[data-auto]').forEach(function (n) {
    setTimeout(function () { n.hidden = true; }, 6000);
  });
  document.querySelectorAll('[data-print]').forEach(function (b) {
    b.addEventListener('click', function () { window.print(); });
  });
  document.querySelectorAll('form[data-confirm]').forEach(function (f) {
    f.addEventListener('submit', function (e) {
      if (!window.confirm(f.dataset.confirm)) { e.preventDefault(); }
    });
  });
})();
