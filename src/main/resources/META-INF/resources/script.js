(function () {
  // ===== Menu aktif di sidebar =====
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

    var tree = link.closest('.nav-treeview');
    if (tree) {
      var parent = tree.closest('.nav-item');
      parent.classList.add('menu-open');
      parent.querySelector(':scope > .nav-link').classList.add('active');
    }
  });

  if (!window.jQuery) return;

  $(function () {
    // ===== DataTables =====
    if ($.fn.DataTable && $('#staffTable').length && !$.fn.DataTable.isDataTable('#staffTable')) {
      $('#staffTable').DataTable({
        paging: true,
        pagingType: 'full_numbers',
        pageLength: 10,
        lengthMenu: [5, 10, 20],
        searching: true,
        info: true,
        order: [],
        language: {
          search: 'Cari:',
          lengthMenu: 'Tampilkan _MENU_ data',
          info: 'Menampilkan _START_ - _END_ dari _TOTAL_ data',
          infoEmpty: 'Tidak ada data',
          zeroRecords: 'Data tidak ditemukan',
          paginate: { first: '<<', previous: '<', next: '>', last: '>>' }
        }
      });
    }

    // ===== Foto profil =====
    var $input = $('#fileUpload');
    var $img = $('#avatarPreview');
    var $box = $('.user-avatar-preview');
    var $placeholder = $('#avatarPlaceholder');
    var $feedback = $('#avatarFeedback');

    function hasImage() {
      var src = $img.attr('src');
      return !!src && !src.endsWith('image_null.jpg');
    }

    function refresh() {
      var src = $img.attr('src');
      var locked = hasImage();

      $img.prop('hidden', !src);
      $placeholder.toggleClass('d-flex', !src).toggleClass('d-none', !!src);
      $('#avatarHelp').prop('hidden', locked);
      $input.attr('aria-disabled', locked).css('opacity', locked ? 0.6 : 1);
      $box.add($input).css('cursor', locked ? 'not-allowed' : 'pointer');
    }

    function reset() {
      $input.val('');
      $img.removeAttr('src');
      $feedback.prop('hidden', true).text('');
      refresh();
    }

    $box.on('click', function () {
      if (!hasImage() && $input.length) $input[0].click();
    });

    $input.on('click', function (e) {
      if (hasImage()) e.preventDefault();
    });

    $input.on('change', function () {
      var file = this.files[0];
      if (!file) return reset();

      if (!file.type.startsWith('image/')) {
        reset();
        $feedback.text('File harus berupa gambar.').prop('hidden', false);
        return;
      }

      var reader = new FileReader();
      reader.onload = function (e) {
        $img.attr('src', e.target.result);
        $feedback.prop('hidden', true).text('');
        refresh();
      };
      reader.readAsDataURL(file);
    });

    $('#staticBackdrop').on('hidden.bs.modal', reset);

    refresh();

    // ===== Spinner saat menyimpan =====
    $('#userForm').on('submit', function () {
      $('#btnSimpan')
        .prop('disabled', true)
        .html('<span class="spinner-border spinner-border-sm mr-1"></span> Menyimpan...');
    });

    // ===== Notifikasi hasil proses =====
    var params = new URLSearchParams(window.location.search);
    var status = params.get('status');
    if (status === 'ok' || status === 'error') {
      var ok = status === 'ok';
      var alasan = {
        kosong: 'Ada isian yang kosong.',
        username: 'Username sudah dipakai.',
        file: 'Foto harus gambar, maksimal 5 MB.',
        format: 'Format gambar tidak didukung, pakai JPG atau PNG.',
        drive: 'Upload ke Drive gagal, cek terminal.'
      }[params.get('reason')] || '';

      $('<div class="alert alert-dismissible">')
        .addClass(ok ? 'alert-success' : 'alert-danger')
        .text(ok ? 'User berhasil disimpan.' : 'User gagal disimpan. ' + alasan)
        .append('<button type="button" class="close" data-dismiss="alert">&times;</button>')
        .prependTo('.content > .container-fluid');

      history.replaceState(null, '', window.location.pathname);
    }
  });
})();