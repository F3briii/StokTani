package stoktani.application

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