const formatRupiah = (angka) =>
  new Intl.NumberFormat("id-ID", {
    style: "currency",
    currency: "IDR",
    minimumFractionDigits: 0
  }).format(angka);

let modeEditKode = null;
let cacheBarang = [];

// ================= NAVIGASI SIDEBAR =================
function pindahHalaman(targetId) {
  document.querySelectorAll(".page").forEach((p) => p.classList.remove("active"));
  document.querySelectorAll(".nav-btn").forEach((b) => b.classList.remove("active"));

  document.getElementById(targetId)?.classList.add("active");
  document.querySelector(`.nav-btn[data-target="${targetId}"]`)?.classList.add("active");

  localStorage.setItem("stoktani_halaman_aktif", targetId);

  if (targetId === "page-dashboard") muatDashboard();
  if (targetId === "page-barang") muatDataBarang();
  if (targetId === "page-stok-masuk") muatDropdownBarang("masuk-barang");
  if (targetId === "page-distribusi") {
    muatDropdownBarang("dist-barang");
    muatDistribusi();
  }
  if (targetId === "page-laporan") {
    const periode = document.getElementById("lap-periode")?.value || "Semua Periode";
    muatLaporan(periode);
  }
}

// ================= DASHBOARD =================
async function muatDashboard() {
  try {
    const res = await fetch("/api/dashboard");
    const data = await res.json();

    document.getElementById("dash-total-barang").textContent = data.totalJenisBarang;
    document.getElementById("dash-stok-menipis").textContent = data.jumlahStokMenipis;
    document.getElementById("dash-distribusi-diproses").textContent = data.distribusiDiproses;

    const tbody = document.getElementById("dash-tabel-peringatan");
    if (!data.peringatanStok || data.peringatanStok.length === 0) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">Semua stok barang aman di atas batas minimum.</td></tr>`;
    } else {
      tbody.innerHTML = data.peringatanStok
        .map(
          (item) => `
          <tr>
            <td><strong>${item.kode}</strong></td>
            <td>${item.nama}</td>
            <td>${item.kategori}</td>
            <td><strong>${item.stokSaatIni}</strong></td>
            <td>${item.stokMinimum}</td>
            <td><span class="badge-danger">Menipis</span></td>
          </tr>`
        )
        .join("");
    }

    const chart = document.getElementById("dash-grafik-kategori");
    if (!data.stokPerKategori || data.stokPerKategori.length === 0) {
      chart.innerHTML = `<p class="empty-cell">Belum ada data kategori.</p>`;
    } else {
      const maxStok = Math.max(...data.stokPerKategori.map((r) => r.totalStok), 1);
      chart.innerHTML = data.stokPerKategori
        .map((r) => {
          const persen = Math.round((r.totalStok / maxStok) * 100);
          return `
            <div class="bar-item">
              <div class="bar-item-header">
                <span>${r.kategori}</span>
                <span>${r.totalStok} unit</span>
              </div>
              <div class="bar-track">
                <div class="bar-fill" style="width: ${persen}%"></div>
              </div>
            </div>`;
        })
        .join("");
    }
  } catch (err) {
    console.error("Gagal memuat dashboard:", err);
  }
}

// ================= DATA BARANG =================
async function muatDataBarang() {
  const q = document.getElementById("filter-barang-q")?.value || "";
  const kat = document.getElementById("filter-barang-kategori")?.value || "Semua";
  const res = await fetch(`/api/barang?q=${encodeURIComponent(q)}&kategori=${encodeURIComponent(kat)}`);
  const data = await res.json();
  cacheBarang = data;

  const tbody = document.getElementById("tabel-barang");
  if (!tbody) return;

  if (data.length === 0) {
    tbody.innerHTML = `<tr><td colspan="7" class="empty-cell">Tidak ada barang ditemukan.</td></tr>`;
    return;
  }

  tbody.innerHTML = data
    .map(
      (b) => `
      <tr>
        <td><strong>${b.kode}</strong></td>
        <td>${b.nama}</td>
        <td>${b.kategori}</td>
        <td><strong>${b.totalStok}</strong></td>
        <td>${b.stokMinimum}</td>
        <td>${formatRupiah(b.harga)}</td>
        <td>
          <button type="button" class="btn-sm btn-sm-batch" onclick="lihatBatch('${b.kode}')">Batch</button>
          <button type="button" class="btn-sm btn-sm-edit" onclick="siapkanEdit('${b.kode}')">Edit</button>
          <button type="button" class="btn-sm btn-sm-del" onclick="hapusBarang('${b.kode}')">Hapus</button>
        </td>
      </tr>`
    )
    .join("");
}

async function lihatBatch(kode) {
  const barang = cacheBarang.find((x) => x.kode === kode);
  const nama = barang ? barang.nama : kode;
  const panel = document.getElementById("panel-detail-batch");
  const judul = document.getElementById("judul-detail-batch");
  const tbody = document.getElementById("tabel-detail-batch");
  panel.style.display = "block";
  panel.scrollIntoView({ behavior: "smooth", block: "nearest" });
  judul.textContent = `Rincian Batch — ${kode} (${nama})`;

  const res = await fetch(`/api/barang/${encodeURIComponent(kode)}/batch`);
  const batches = await res.json();

  if (batches.length === 0) {
    tbody.innerHTML = `<tr><td colspan="5" class="empty-cell">Belum ada batch stok masuk untuk barang ini.</td></tr>`;
    return;
  }

  tbody.innerHTML = batches
    .map(
      (bt) => `
      <tr>
        <td><strong>${bt.kodeBatch}</strong></td>
        <td>${bt.pemasok}</td>
        <td>${bt.tanggalMasuk}</td>
        <td>${bt.jumlahMasuk}</td>
        <td><strong>${bt.jumlahTersisa}</strong></td>
      </tr>`
    )
    .join("");
}

function siapkanEdit(kode) {
  const b = cacheBarang.find((x) => x.kode === kode);
  if (!b) return alert("Data barang tidak ditemukan.");

  modeEditKode = b.kode;
  const panel = document.getElementById("panel-form-barang");
  panel.style.display = "block";
  panel.scrollIntoView({ behavior: "smooth", block: "start" });

  document.getElementById("judul-form-barang").textContent = `Edit Barang (${b.kode})`;
  document.getElementById("input-kode").value = b.kode;
  document.getElementById("input-kode").disabled = true;
  document.getElementById("input-nama").value = b.nama;
  document.getElementById("input-kategori").value = b.kategori;
  document.getElementById("input-stok-min").value = b.stokMinimum;
  document.getElementById("input-harga").value = b.harga;
}

async function hapusBarang(kode) {
  if (!confirm(`Yakin ingin menghapus barang ${kode}?`)) return;
  const res = await fetch(`/api/barang/${encodeURIComponent(kode)}`, { method: "DELETE" });
  const data = await res.json();
  if (!res.ok) return alert(data.error || "Gagal menghapus barang");
  muatDataBarang();
  muatDropdownBarang("masuk-barang");
  muatDropdownBarang("dist-barang");
  muatDashboard();
}

// ================= DROPDOWN BARANG (STOK MASUK & DISTRIBUSI) =================
async function muatDropdownBarang(selectId) {
  const select = document.getElementById(selectId);
  if (!select) return;
  const prev = select.value;
  const res = await fetch("/api/barang");
  const data = await res.json();
  select.innerHTML =
    `<option value="">-- Pilih Barang --</option>` +
    data.map((b) => `<option value="${b.kode}">${b.kode} — ${b.nama} (Stok: ${b.totalStok})</option>`).join("");
  if (prev) {
    select.value = prev;
    if (selectId === "masuk-barang") muatRiwayatBatch(prev);
  }
}

// ================= STOK MASUK =================
async function muatRiwayatBatch(kodeBarang) {
  const tbody = document.getElementById("tabel-riwayat-masuk");
  if (!tbody) return;
  if (!kodeBarang) {
    tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">Pilih barang di atas untuk melihat riwayat batch.</td></tr>`;
    return;
  }
  const res = await fetch(`/api/barang/${encodeURIComponent(kodeBarang)}/batch`);
  const batches = await res.json();
  if (batches.length === 0) {
    tbody.innerHTML = `<tr><td colspan="6" class="empty-cell">Belum ada batch untuk ${kodeBarang}.</td></tr>`;
    return;
  }
  tbody.innerHTML = batches
    .map(
      (bt) => `
      <tr>
        <td><strong>${bt.kodeBatch}</strong></td>
        <td>${bt.kodeBarang}</td>
        <td>${bt.pemasok}</td>
        <td>${bt.tanggalMasuk}</td>
        <td>${bt.jumlahMasuk}</td>
        <td><strong>${bt.jumlahTersisa}</strong></td>
      </tr>`
    )
    .join("");
}

// ================= DISTRIBUSI (FIFO) =================
async function muatDistribusi() {
  const tbody = document.getElementById("tabel-distribusi");
  if (!tbody) return;
  const res = await fetch("/api/distribusi");
  const data = await res.json();

  if (!data || data.length === 0) {
    tbody.innerHTML = `<tr><td colspan="8" class="empty-cell">Belum ada data distribusi.</td></tr>`;
    return;
  }

  tbody.innerHTML = data
    .map((d) => {
      const alokasiText = (d.rincianBatch || [])
        .map((a) => `${a.kodeBatch} (${a.jumlahDiambil})`)
        .join(", ");

      let statusClass = "status-diproses";
      let tombolAksi = `<button type="button" class="btn-sm btn-sm-batch" onclick="lanjutkanStatus('${d.idDistribusi}')">Kirim</button>`;

      if (d.status === "Dikirim") {
        statusClass = "status-dikirim";
        tombolAksi = `<button type="button" class="btn-sm btn-sm-edit" onclick="lanjutkanStatus('${d.idDistribusi}')">Tandai Diterima</button>`;
      } else if (d.status === "Diterima") {
        statusClass = "status-diterima";
        tombolAksi = `<span class="text-done">Selesai</span>`;
      }

      return `
        <tr>
          <td><strong>${d.idDistribusi}</strong></td>
          <td>${d.penerima}</td>
          <td>${d.kodeBarang}</td>
          <td><strong>${d.jumlahDiminta}</strong></td>
          <td>${alokasiText || "-"}</td>
          <td>${d.tanggalDistribusi}</td>
          <td><span class="badge-status ${statusClass}">${d.status}</span></td>
          <td>${tombolAksi}</td>
        </tr>`;
    })
    .join("");
}

async function lanjutkanStatus(idDistribusi) {
  const res = await fetch(`/api/distribusi/${encodeURIComponent(idDistribusi)}/status`, {
    method: "PUT"
  });
  const data = await res.json();
  if (!res.ok) return alert(data.error || "Gagal memperbarui status");
  muatDistribusi();
  muatDashboard();
}

// ================= LAPORAN =================
async function muatLaporan(periode = "Semua Periode") {
  try {
    const res = await fetch(`/api/laporan?periode=${encodeURIComponent(periode)}`);
    const data = await res.json();

    document.getElementById("lap-label-periode").textContent = data.periode;
    document.getElementById("lap-total-nilai").textContent = formatRupiah(data.totalNilaiPersediaan);

    const tbodyKat = document.getElementById("lap-tabel-kategori");
    tbodyKat.innerHTML = data.rekapKategori.length
      ? data.rekapKategori
          .map(
            (r) => `
            <tr>
              <td><strong>${r.kategori}</strong></td>
              <td>${r.jumlahJenis}</td>
              <td>${r.totalStok}</td>
              <td><strong>${formatRupiah(r.totalNilai)}</strong></td>
            </tr>`
          )
          .join("")
      : `<tr><td colspan="4" class="empty-cell">Belum ada data kategori.</td></tr>`;

    const tbodyKritis = document.getElementById("lap-tabel-kritis");
    tbodyKritis.innerHTML = data.barangKritis.length
      ? data.barangKritis
          .map(
            (k) => `
            <tr>
              <td><strong>${k.kode}</strong></td>
              <td>${k.nama}</td>
              <td>${k.kategori}</td>
              <td><strong>${k.stokSaatIni}</strong></td>
              <td>${k.stokMinimum}</td>
              <td>${formatRupiah(k.nilaiPersediaan)}</td>
            </tr>`
          )
          .join("")
      : `<tr><td colspan="6" class="empty-cell">Tidak ada barang dalam kondisi kritis.</td></tr>`;
  } catch (err) {
    console.error("Gagal memuat laporan:", err);
  }
}

// ================= INIT =================
document.addEventListener("DOMContentLoaded", () => {
  // Navigasi
  document.querySelectorAll(".nav-btn").forEach((btn) => {
    btn.addEventListener("click", () => pindahHalaman(btn.dataset.target));
  });

  // Search global -> arahkan ke halaman Data Barang
  document.getElementById("global-search")?.addEventListener("input", (e) => {
    const val = e.target.value;
    const filterQ = document.getElementById("filter-barang-q");
    if (filterQ) filterQ.value = val;
    if (val.trim().length > 0) {
      pindahHalaman("page-barang");
    } else {
      muatDataBarang();
    }
  });

  // Form Barang
  const btnBuka = document.getElementById("btn-buka-tambah-barang");
  const btnTutup = document.getElementById("btn-tutup-form-barang");
  const btnBatal = document.getElementById("btn-batal-barang");
  const panelForm = document.getElementById("panel-form-barang");
  const formBarang = document.getElementById("form-barang");

  const tutupFormBarang = () => {
    panelForm.style.display = "none";
    formBarang.reset();
    document.getElementById("input-kode").disabled = false;
    modeEditKode = null;
  };

  btnBuka?.addEventListener("click", () => {
    modeEditKode = null;
    formBarang.reset();
    document.getElementById("input-kode").disabled = false;
    document.getElementById("judul-form-barang").textContent = "Tambah Barang Baru";
    panelForm.style.display = "block";
  });
  btnTutup?.addEventListener("click", tutupFormBarang);
  btnBatal?.addEventListener("click", tutupFormBarang);
  document.getElementById("btn-tutup-batch")?.addEventListener("click", () => {
    document.getElementById("panel-detail-batch").style.display = "none";
  });

  formBarang?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const payload = {
      kode: document.getElementById("input-kode").value.trim(),
      nama: document.getElementById("input-nama").value.trim(),
      kategori: document.getElementById("input-kategori").value,
      stokMinimum: Number(document.getElementById("input-stok-min").value),
      harga: Number(document.getElementById("input-harga").value)
    };

    const url = modeEditKode ? `/api/barang/${encodeURIComponent(modeEditKode)}` : "/api/barang";
    const method = modeEditKode ? "PUT" : "POST";

    const res = await fetch(url, {
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });
    const data = await res.json();
    if (!res.ok) return alert(data.error || "Gagal menyimpan barang");

    tutupFormBarang();
    muatDataBarang();
    muatDropdownBarang("masuk-barang");
    muatDropdownBarang("dist-barang");
    muatDashboard();
  });

  document.getElementById("filter-barang-q")?.addEventListener("input", muatDataBarang);
  document.getElementById("filter-barang-kategori")?.addEventListener("change", muatDataBarang);

  // Form Stok Masuk
  document.getElementById("masuk-barang")?.addEventListener("change", (e) => {
    muatRiwayatBatch(e.target.value);
  });

  document.getElementById("form-stok-masuk")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const kodeBarang = document.getElementById("masuk-barang").value;
    const pemasok = document.getElementById("masuk-pemasok").value.trim();
    const jumlah = document.getElementById("masuk-jumlah").value.trim();

    const res = await fetch("/api/stok-masuk", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ kodeBarang, pemasok, jumlah })
    });
    const data = await res.json();
    if (!res.ok) return alert(data.error || "Gagal mencatat stok masuk");

    alert(`Berhasil! Batch baru dibuat: ${data.kodeBatch}`);
    document.getElementById("masuk-pemasok").value = "";
    document.getElementById("masuk-jumlah").value = "";
    muatRiwayatBatch(kodeBarang);
    muatDataBarang();
    muatDropdownBarang("masuk-barang");
    muatDropdownBarang("dist-barang");
    muatDashboard();
  });

  // Simulasi FIFO
  document.getElementById("btn-simulasi-fifo")?.addEventListener("click", async () => {
    const kodeBarang = document.getElementById("dist-barang").value;
    const jumlahDiminta = Number(document.getElementById("dist-jumlah").value);

    if (!kodeBarang || jumlahDiminta <= 0) {
      return alert("Pilih barang dan isi jumlah lebih dari 0 terlebih dahulu.");
    }

    const res = await fetch("/api/distribusi/hitung-fifo", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ kodeBarang, jumlahDiminta })
    });
    const data = await res.json();
    if (!res.ok) return alert(data.error || "Gagal menghitung simulasi FIFO");

    const box = document.getElementById("hasil-simulasi-fifo");
    const list = document.getElementById("isi-simulasi-fifo");
    box.style.display = "block";
    list.innerHTML = data
      .map((a) => `<span class="simulasi-chip">${a.kodeBatch}: ambil ${a.jumlahDiambil} unit</span>`)
      .join("");
  });

  // Konfirmasi Distribusi
  document.getElementById("form-distribusi")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const penerima = document.getElementById("dist-penerima").value.trim();
    const kodeBarang = document.getElementById("dist-barang").value;
    const jumlahDiminta = Number(document.getElementById("dist-jumlah").value);

    const res = await fetch("/api/distribusi", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ penerima, kodeBarang, jumlahDiminta })
    });
    const data = await res.json();
    if (!res.ok) return alert(data.error || "Gagal membuat distribusi");

    alert(`Distribusi ${data.idDistribusi} berhasil dibuat!`);
    document.getElementById("form-distribusi").reset();
    document.getElementById("hasil-simulasi-fifo").style.display = "none";
    muatDistribusi();
    muatDropdownBarang("dist-barang");
    muatDropdownBarang("masuk-barang");
    muatDataBarang();
    muatDashboard();
  });

  // Filter Periode Laporan
  document.getElementById("lap-periode")?.addEventListener("change", (e) => {
    muatLaporan(e.target.value);
  });

  // Load awal
  const halamanTersimpan = localStorage.getItem("stoktani_halaman_aktif") || "page-dashboard";
  const halamanValid = document.getElementById(halamanTersimpan) ? halamanTersimpan : "page-dashboard";

  
  muatDashboard();
  muatDataBarang();
  muatDropdownBarang("masuk-barang");
  muatDropdownBarang("dist-barang");
  muatDistribusi();
  pindahHalaman(halamanValid);
});