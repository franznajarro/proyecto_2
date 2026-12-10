(function () {
  var form = document.getElementById('formVenta');
  if (!form) { return; }
  var IGV = parseFloat(form.dataset.igv) || 0.18;
  var cont = document.getElementById('lineas');
  var aviso = document.getElementById('aviso');
  var confirmar = document.getElementById('confirmar');

  function dinero(n) { return 'S/ ' + n.toFixed(2); }

  function recalcular() {
    var subtotal = 0, excede = false, hayProducto = false;
    cont.querySelectorAll('.line').forEach(function (l) {
      var opt = l.querySelector('.producto').selectedOptions[0];
      var precio = opt && opt.dataset.precio ? parseFloat(opt.dataset.precio) : 0;
      var stock = opt && opt.dataset.stock ? parseInt(opt.dataset.stock, 10) : null;
      var input = l.querySelector('.cantidad');
      var cant = parseInt(input.value, 10) || 0;
      var sub = precio * cant;
      var mal = stock !== null && cant > stock;
      subtotal += sub;
      if (opt && opt.value) { hayProducto = true; }
      if (mal) { excede = true; }
      l.querySelector('.sub').textContent = sub.toFixed(2);
      input.classList.toggle('is-invalid', mal);
    });
    var igv = Math.round(subtotal * IGV * 100) / 100;
    document.getElementById('subtotal').textContent = dinero(subtotal);
    document.getElementById('igv').textContent = dinero(igv);
    document.getElementById('total').textContent = dinero(subtotal + igv);
    aviso.hidden = !excede;
    if (confirmar) { confirmar.disabled = excede || !hayProducto; }
  }

  document.getElementById('agregar').addEventListener('click', function () {
    var copia = cont.querySelector('.line').cloneNode(true);
    copia.querySelector('.producto').value = '';
    copia.querySelector('.cantidad').value = 1;
    copia.querySelector('.cantidad').classList.remove('is-invalid');
    copia.querySelector('.sub').textContent = '0.00';
    cont.appendChild(copia);
    recalcular();
  });

  cont.addEventListener('click', function (e) {
    var quitar = e.target.closest('.quitar');
    if (quitar && cont.querySelectorAll('.line').length > 1) {
      quitar.closest('.line').remove();
      recalcular();
    }
  });
  cont.addEventListener('input', recalcular);
  cont.addEventListener('change', recalcular);
  recalcular();
})();
