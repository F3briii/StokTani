// ================= NAVIGASI ANTAR-HALAMAN (FEBRI) =================
document.querySelectorAll('.nav-btn').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('.page').forEach(p => p.classList.remove('active'));

    btn.classList.add('active');
    const targetId = btn.getAttribute('data-target');
    document.getElementById(targetId).classList.add('active');

    if (targetId === 'page-dashboard') loadDashboard();
    if (targetId === 'page-laporan') loadLaporan();
  });
});

function formatRupiah(angka) {
  return 'Rp ' + Number(angka).toLocaleString('id-ID');
}

async function loadDashboard() {
  try {
    const res = await fetch('/api/dashboard');
    const data = await res.json();

    document.getElementById('dash-total-barang').textContent = data.totalJenisBarang;
    document.getElementById('dash-stok-menipis').textContent = data.jumlahStokMenipis;
    document.getElementById('dash-distribusi-diproses').textContent = data.distribusiDiproses;

    // Render tabel peringatan stok menipis
    const tbody = document.getElementById('dash-tabel-peringatan');
    if (data.peringatanStok.length === 0) {
      tbody.innerHTML = '<tr><td colspan="6">Semua stok aman di atas batas minimum.</td></tr>';
    } else {
      tbody.innerHTML = data.peringatanStok.map(item => `
        <tr>
          <td>${item.kode}</td>
          <td><strong>${item.nama}</strong></td>
          <td>${item.kategori}</td>
          <td>${item.stokSaatIni}</td>
          <td>${item.stokMinimum}</td>
          <td><span class="badge-danger">Stok Menipis</span></td>
        </tr>
      `).join('');
    }

    // Render grafik batang stok per kategori
    const grafik = document.getElementById('dash-grafik-kategori');
    const maxStok = Math.max(...data.stokPerKategori.map(k => k.totalStok), 1);

    grafik.innerHTML = data.stokPerKategori.map(k => {
      const persen = Math.round((k.totalStok / maxStok) * 100);
      return `
        <div class="bar-item">
          <div class="bar-item-header">
            <span><strong>${k.kategori}</strong> (${k.jumlahJenis} jenis)</span>
            <span>${k.totalStok} unit</span>
          </div>
          <div class="bar-track">
            <div class="bar-fill" style="width: ${persen}%"></div>
          </div>
        </div>
      `;
    }).join('');
  } catch (err) {
    console.error('Gagal memuat dashboard:', err);
  }
}

async function loadLaporan() {
  try {
    const periode = document.getElementById('lap-periode').value;
    const res = await fetch(`/api/laporan?periode=${encodeURIComponent(periode)}`);
    const data = await res.json();

    document.getElementById('lap-label-periode').textContent = data.periode;
    document.getElementById('lap-total-nilai').textContent = formatRupiah(data.totalNilaiPersediaan);

    // Render tabel rekap per kategori
    const tbodyKat = document.getElementById('lap-tabel-kategori');
    tbodyKat.innerHTML = data.rekapKategori.map(k => `
      <tr>
        <td><strong>${k.kategori}</strong></td>
        <td>${k.jumlahJenis}</td>
        <td>${k.totalStok}</td>
        <td>${formatRupiah(k.totalNilai)}</td>
      </tr>
    `).join('');

    // Render tabel daftar barang kritis
    const tbodyKritis = document.getElementById('lap-tabel-kritis');
    if (data.barangKritis.length === 0) {
      tbodyKritis.innerHTML = '<tr><td colspan="6">Tidak ada barang dalam status kritis.</td></tr>';
    } else {
      tbodyKritis.innerHTML = data.barangKritis.map(b => `
        <tr>
          <td>${b.kode}</td>
          <td><strong>${b.nama}</strong></td>
          <td>${b.kategori}</td>
          <td><span class="badge-danger">${b.stokSaatIni}</span></td>
          <td>${b.stokMinimum}</td>
          <td>${formatRupiah(b.nilaiPersediaan)}</td>
        </tr>
      `).join('');
    }
  } catch (err) {
    console.error('Gagal memuat laporan:', err);
  }
}

document.getElementById('lap-periode').addEventListener('change', loadLaporan);


loadDashboard();