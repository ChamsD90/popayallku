(function () {
const toggle = document.getElementById('toggle');
const pwd = document.getElementById('password');
toggle.addEventListener('click', () => {
  const show = pwd.type === 'password';
  pwd.type = show ? 'text' : 'password';
  toggle.textContent = show ? 'Sembunyikan' : 'Tampilkan';
});
})();