package stoktani.application

import stoktani.domain.*
import stoktani.repository.InMemoryRepository

object StokTaniService {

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
    val barang = InMemoryRepository.getAllBarang
    val batch = InMemoryRepository.getAllBatch
    val distribusi = InMemoryRepository.getAllDistribusi

    val kritis = StokLogic.daftarBarangKritis(barang, batch, StokLogic.stokMenipis, StokLogic.hitungNilai)
    val perKategori = StokLogic.rekapPerKategori(barang, batch, StokLogic.hitungNilai)
    val diproses = distribusi.count(_.status == "Diproses")

    RingkasanDashboard(
      totalJenisBarang = barang.size,
      jumlahStokMenipis = kritis.size,
      distribusiDiproses = diproses,
      peringatanStok = kritis,
      stokPerKategori = perKategori
    )

  def getLaporanData(periode: String): LaporanPersediaan =
    val barang = InMemoryRepository.getAllBarang
    val batch = InMemoryRepository.getAllBatch

    val rekap = StokLogic.rekapPerKategori(barang, batch, StokLogic.hitungNilai)
    val kritis = StokLogic.daftarBarangKritis(barang, batch, StokLogic.stokMenipis, StokLogic.hitungNilai)
    val totalNilai = rekap.map(_.totalNilai).foldLeft(0.0)(_ + _)

    LaporanPersediaan(
      periode = periode,
      totalNilaiPersediaan = totalNilai,
      rekapKategori = rekap,
      barangKritis = kritis
    )
}package stoktani.application

import stoktani.domain.{Barang, BatchStok, StokLogic}
import stoktani.repository.InMemoryRepository
import java.time.LocalDate

// DTO (Data Transfer Object) untuk menampilkan barang beserta total stok & statusnya ke UI
case class BarangDenganStok(
  kode: String,
  nama: String,
  kategori: String,
  satuan: String,
  stokMinimum: Int,
  harga: Double,
  totalStok: Int,
  statusStok: String
)

object StokTaniService:

  def ambilDaftarBarang(kataKunci: String = "", kategori: String = ""): List[BarangDenganStok] =
    val semuaBarang = InMemoryRepository.getSemuaBarang
    val semuaBatch  = InMemoryRepository.getSemuaBatch

    // Menggabungkan dua predikat filter menggunakan HOF saringBarang
    val predikatGabungan: Barang => Boolean = b =>
      StokLogic.filterNama(kataKunci)(b) && StokLogic.filterKategori(kategori)(b)

    StokLogic.saringBarang(semuaBarang, predikatGabungan).map { b =>
      val total  = StokLogic.hitungTotalStok(b.kode, semuaBatch)
      val status = if total <= b.stokMinimum then "Menipis" else "Aman"
      BarangDenganStok(b.kode, b.nama, b.kategori, b.satuan, b.stokMinimum, b.harga, total, status)
    }

  def ambilBatchByBarang(kodeBarang: String): List[BatchStok] =
    InMemoryRepository.getSemuaBatch.filter(_.kodeBarang == kodeBarang)

  def tambahBarang(barang: Barang): Either[String, Barang] =
    StokLogic.tambahBarangBaru(InMemoryRepository.getSemuaBarang, barang).map { listBaru =>
      InMemoryRepository.simpanSemuaBarang(listBaru)
      barang
    }

  def ubahBarang(kode: String, barangUpdate: Barang): Either[String, Barang] =
    StokLogic.perbaruiBarang(InMemoryRepository.getSemuaBarang, kode, barangUpdate).map { listBaru =>
      InMemoryRepository.simpanSemuaBarang(listBaru)
      barangUpdate.copy(kode = kode)
    }

  def hapusBarang(kode: String): Either[String, String] =
    StokLogic.hapusBarangByKode(InMemoryRepository.getSemuaBarang, kode).map { listBaru =>
      InMemoryRepository.simpanSemuaBarang(listBaru)
      s"Barang $kode berhasil dihapus."
    }

  def catatStokMasuk(kodeBarang: String, pemasok: String, jumlahStr: String): Either[String, BatchStok] =
    val barangAda = InMemoryRepository.getSemuaBarang.exists(_.kode == kodeBarang)
    if !barangAda then
      Left(s"Kode barang '$kodeBarang' tidak ditemukan.")
    else if pemasok.trim.isEmpty then
      Left("Nama pemasok tidak boleh kosong.")
    else
      StokLogic.validasiJumlahMasuk(jumlahStr).map { jumlahValid =>
        val batchLama = InMemoryRepository.getSemuaBatch
        val batchBaru = StokLogic.buatBatchBaru(batchLama, kodeBarang, pemasok, jumlahValid, LocalDate.now())
        InMemoryRepository.simpanSemuaBatch(batchLama :+ batchBaru)
        batchBaru
      }