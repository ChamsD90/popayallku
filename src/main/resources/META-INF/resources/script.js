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

      // Buka dan tandai menu induk (Manajemen)
      var tree = link.closest('.nav-treeview');
      if (tree) {
        var parent = tree.closest('.nav-item');
        parent.classList.add('menu-open');
        parent.querySelector(':scope > .nav-link').classList.add('active');
      }
    });

    
    console.log($('#staffTable'));
    if (!$.fn.DataTable.isDataTable('#staffTable')) {
      $('#staffTable').DataTable({
        paging: true,                 // tombol halaman
        pagingType: 'full_numbers',   // First, Previous, 1 2 3, Next, Last
        pageLength: 10,
        lengthMenu: [5, 10, 20],      // pilihan jumlah baris
        searching: true,              // kotak pencarian
        info: true,                   // "Showing 1 to 10 of 25 entries"
        order: [],
        language: {
          search: 'Cari:',
          lengthMenu: 'Tampilkan _MENU_ data',
          info: 'Menampilkan _START_ - _END_ dari _TOTAL_ data',
          infoEmpty: 'Tidak ada data',
          zeroRecords: 'Data tidak ditemukan',
          paginate: {
            first: '<<',
            previous: '<',
            next: '>',
            last: '>>'
          }
        }
      });
    }

    var avatarInput = document.getElementById('fileUpload');
    var avatarPreview = document.getElementById('avatarPreview');
    var avatarPlaceholder = document.getElementById('avatarPlaceholder');
    var avatarFeedback = document.getElementById('avatarFeedback');
    var avatarPreviewUrl;

    if (avatarInput && avatarPreview && avatarPlaceholder && avatarFeedback) {
      avatarInput.addEventListener('change', function () {
        var file = avatarInput.files && avatarInput.files[0];

        if (avatarPreviewUrl) {
          URL.revokeObjectURL(avatarPreviewUrl);
          avatarPreviewUrl = undefined;
        }

        avatarPreview.removeAttribute('src');
        avatarPreview.hidden = true;
        avatarPlaceholder.hidden = false;
        avatarInput.classList.remove('is-invalid');
        avatarFeedback.textContent = '';
        avatarFeedback.hidden = true;

        if (!file) return;

        if (!file.type || !file.type.startsWith('image/')) {
          avatarInput.value = '';
          avatarInput.classList.add('is-invalid');
          avatarFeedback.textContent = 'Pilih file gambar yang valid.';
          avatarFeedback.hidden = false;
          return;
        }

        avatarPreviewUrl = URL.createObjectURL(file);
        avatarPreview.onload = function () {
          avatarPreview.hidden = false;
          avatarPlaceholder.hidden = true;
        };
        avatarPreview.onerror = function () {
          URL.revokeObjectURL(avatarPreviewUrl);
          avatarPreviewUrl = undefined;
          avatarPreview.removeAttribute('src');
          avatarInput.value = '';
          avatarInput.classList.add('is-invalid');
          avatarFeedback.textContent = 'Foto tidak dapat ditampilkan. Pilih gambar lain.';
          avatarFeedback.hidden = false;
        };
        avatarPreview.src = avatarPreviewUrl;
      });
    }

  })(); 