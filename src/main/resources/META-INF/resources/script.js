  (function () {
    function clean(path) {
      return path.replace(/\/+$/, '') || '/';
    }

    var current = clean(window.location.pathname);

    document.querySelectorAll('.nav-sidebar a.nav-link').forEach(function (link) {
      var href = link.getAttribute('href');
      if (!href || href === '#') return;

      var match = clean(link.pathname) === current;
      link.classList.toggle('active', match);
      if (!match) return;

      // Open and highlight the parent menu (Manajemen)
      var tree = link.closest('.nav-treeview');
      if (tree) {
        var parent = tree.closest('.nav-item');
        parent.classList.add('menu-open');
        parent.querySelector(':scope > .nav-link').classList.add('active');
      }
    });
  })();
  
    (function () {
    // Ambil bagian terakhir URL, mis. /app/dashboard/ -> "dashboard"
    function lastSegment(path) {
      return path.split('/').filter(Boolean).pop() || 'dashboard';
    }

    var current = lastSegment(window.location.pathname);

    document.querySelectorAll('.nav-sidebar a.nav-link').forEach(function (link) {
      link.classList.toggle('active', lastSegment(link.pathname) === current);
    });
  })();