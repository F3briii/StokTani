package stoktani.application

import stoktani.domain.*
import stoktani.repository.InMemoryRepository
import java.time.LocalDate

case class BarangDenganStok(
  kode: String,
  nama: String,
  kategori: String,
  stokMinimum: Int,
  harga: Double,
  totalStok: Int
)

object StokTaniService:

  //DATA BARANG & STOK MASUK

  def ambilDaftarBarang(kataKunci: String = "", kategori: String = ""): List[BarangDenganStok] =
    val semuaBarang = InMemoryRepository.getSemuaBarang
    val semuaBatch  = InMemoryRepository.getSemuaBatch

    val predikat: Barang => Boolean = b =>
      StokLogic.filterNama(kataKunci)(b) && StokLogic.filterKategori(kategori)(b)

    StokLogic
      .saringBarang(semuaBarang, predikat)
      .map { b =>
        val total = StokLogic.hitungTotalStok(b.kode, semuaBatch)
        BarangDenganStok(b.kode, b.nama, b.kategori, b.stokMinimum, b.harga, total)
      }

  def ambilBatchByBarang(kodeBarang: String): List[BatchStok] =
    InMemoryRepository.getSemuaBatch
      .filter(_.kodeBarang.equalsIgnoreCase(kodeBarang))
      .sortBy(_.tanggalMasuk.toEpochDay)

  def tambahBarang(barangBaru: Barang): Either[String, Barang] =
    val daftarLama = InMemoryRepository.getSemuaBarang
    StokLogic.tambahBarangBaru(daftarLama, barangBaru).map { daftarBaru =>
      InMemoryRepository.simpanSemuaBarang(daftarBaru)
      barangBaru
    }

  def ubahBarang(kode: String, dataUpdate: Barang): Either[String, Barang] =
    val daftarLama = InMemoryRepository.getSemuaBarang
    StokLogic.perbaruiBarang(daftarLama, kode, dataUpdate).map { daftarBaru =>
      InMemoryRepository.simpanSemuaBarang(daftarBaru)
      dataUpdate.copy(kode = kode)
    }

  def hapusBarang(kode: String): Either[String, String] =
    val daftarLama = InMemoryRepository.getSemuaBarang
    StokLogic.hapusBarangByKode(daftarLama, kode).map { daftarBaru =>
      InMemoryRepository.simpanSemuaBarang(daftarBaru)
      s"Barang dengan kode '$kode' berhasil dihapus."
    }

  def catatStokMasuk(kodeBarang: String, pemasok: String, jumlahStr: String): Either[String, BatchStok] =
    val daftarBarang = InMemoryRepository.getSemuaBarang
    val daftarBatch  = InMemoryRepository.getSemuaBatch

    if !daftarBarang.exists(_.kode.equalsIgnoreCase(kodeBarang)) then
      Left(s"Barang dengan kode '$kodeBarang' tidak ditemukan.")
    else if pemasok.trim.isEmpty then
      Left("Nama pemasok tidak boleh kosong.")
    else
      StokLogic.validasiJumlahMasuk(jumlahStr).map { jumlah =>
        val batchBaru = StokLogic.buatBatchBaru(daftarBatch, kodeBarang, pemasok, jumlah, LocalDate.now())
        InMemoryRepository.simpanSemuaBatch(daftarBatch :+ batchBaru)
        batchBaru
      }

  //DISTRIBUSI & FIFO
  def ambilSemuaDistribusi: List[Distribusi] =
    InMemoryRepository.getSemuaDistribusi

  def simulasiAlokasiFIFO(kodeBarang: String, jumlahDiminta: Int): Either[String, List[AlokasiBatch]] =
    val semuaBatch = InMemoryRepository.getSemuaBatch
    StokLogic.validasiPermintaanDistribusi(kodeBarang, jumlahDiminta, semuaBatch).map { validJumlah =>
      val batchUrut           = StokLogic.urutkanBatchFIFO(kodeBarang, semuaBatch)
      val (rincianAlokasi, _) = StokLogic.alokasiFIFO(validJumlah, batchUrut)
      rincianAlokasi
    }

  def konfirmasiDistribusi(penerima: String, kodeBarang: String, jumlahDiminta: Int): Either[String, Distribusi] =
    if penerima.trim.isEmpty then
      Left("Nama penerima tidak boleh kosong.")
    else
      val semuaBatch       = InMemoryRepository.getSemuaBatch
      val daftarDistribusi = InMemoryRepository.getSemuaDistribusi

      StokLogic.validasiPermintaanDistribusi(kodeBarang, jumlahDiminta, semuaBatch).map { validJumlah =>
        val batchUrut                        = StokLogic.urutkanBatchFIFO(kodeBarang, semuaBatch)
        val (rincianAlokasi, batchTerupdate) = StokLogic.alokasiFIFO(validJumlah, batchUrut)
        val batchFinal                       = StokLogic.terapkanPemotonganBatch(semuaBatch, batchTerupdate)
        val distribusiBaru = StokLogic.buatDistribusibaru(
          daftarDistribusi,
          penerima,
          kodeBarang,
          validJumlah,
          rincianAlokasi,
          LocalDate.now()
        )
        InMemoryRepository.simpanSemuaBatch(batchFinal)
        InMemoryRepository.simpanSemuaDistribusi(daftarDistribusi :+ distribusiBaru)
        distribusiBaru
      }

  def lanjutkanStatusDistribusi(idDistribusi: String): Either[String, List[Distribusi]] =
    val daftarLama = InMemoryRepository.getSemuaDistribusi
    StokLogic.ubahStatusBerikutnya(daftarLama, idDistribusi).map { daftarBaru =>
      InMemoryRepository.simpanSemuaDistribusi(daftarBaru)
      daftarBaru
    }

  //DASHBOARD & LAPORAN

  case class RingkasanDashboard(
    totalJenisBarang: Int,
    jumlahStokMenipis: Int,
    distribusiDiproses: Int,
    peringatanStok: List[StokLogic.InfoBarangKritis],
    stokPerKategori: List[StokLogic.RekapKategori]
  )

  case class LaporanPersediaan(
    periode: String,
    totalNilaiPersediaan: Double,
    rekapKategori: List[StokLogic.RekapKategori],
    barangKritis: List[StokLogic.InfoBarangKritis]
  )

  def getDashboardData(): RingkasanDashboard =
    val barang     = InMemoryRepository.getSemuaBarang
    val batch      = InMemoryRepository.getSemuaBatch
    val distribusi = InMemoryRepository.getSemuaDistribusi

    val kritis      = StokLogic.daftarBarangKritis(barang, batch, StokLogic.stokMenipis, StokLogic.hitungNilai)
    val perKategori = StokLogic.rekapPerKategori(barang, batch, StokLogic.hitungNilai)
    val diproses    = distribusi.count(_.status == "Diproses")

    RingkasanDashboard(
      totalJenisBarang   = barang.size,
      jumlahStokMenipis  = kritis.size,
      distribusiDiproses = diproses,
      peringatanStok     = kritis,
      stokPerKategori    = perKategori
    )

  def getLaporanData(periode: String): LaporanPersediaan =
    val barang = InMemoryRepository.getSemuaBarang
    val batch  = InMemoryRepository.getSemuaBatch

    val rekap      = StokLogic.rekapPerKategori(barang, batch, StokLogic.hitungNilai)
    val kritis     = StokLogic.daftarBarangKritis(barang, batch, StokLogic.stokMenipis, StokLogic.hitungNilai)
    val totalNilai = rekap.map(_.totalNilai).foldLeft(0.0)(_ + _)

    LaporanPersediaan(
      periode              = periode,
      totalNilaiPersediaan = totalNilai,
      rekapKategori        = rekap,
      barangKritis         = kritis
    )