(function () {
  var pw = document.getElementById('password');
  var toggle = document.getElementById('toggle');
  if (!pw || !toggle) return;
  toggle.addEventListener('click', function () {
    var show = pw.type === 'password';
    pw.type = show ? 'text' : 'password';
    toggle.textContent = show ? 'Sembunyikan' : 'Tampilkan';
  });
})();